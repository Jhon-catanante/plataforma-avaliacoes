package br.com.plataformaavaliacoes.acesso;

import java.time.Clock;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.plataformaavaliacoes.aluno.AlunoParaAcesso;
import br.com.plataformaavaliacoes.aluno.AlunoService;
import br.com.plataformaavaliacoes.compartilhado.MensagensDeValidacao;
import br.com.plataformaavaliacoes.seguranca.AutenticacaoProgramatica;
import br.com.plataformaavaliacoes.seguranca.UsuarioAutenticado;
import br.com.plataformaavaliacoes.turma.TurmaService;
import br.com.plataformaavaliacoes.usuario.SenhaNovaForm;
import br.com.plataformaavaliacoes.usuario.SenhaService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

/**
 * Entrada do aluno (§2.1): código da turma → escolha do nome → senha (ou criação da senha no primeiro acesso).
 * Sem o código válido, nenhuma tela revela os nomes dos alunos.
 */
@Controller
@RequestMapping("/acesso")
class AcessoAlunoController {

    private static final String REDIRECT_CODIGO = "redirect:/acesso";
    private static final String REDIRECT_LISTA = "redirect:/acesso/alunos";

    private final TurmaService turmaService;
    private final AlunoService alunoService;
    private final SenhaService senhaService;
    private final CodigoDaTurmaLembrado codigoLembrado;
    private final AutenticacaoProgramatica autenticacaoProgramatica;
    private final Clock clock;

    AcessoAlunoController(TurmaService turmaService, AlunoService alunoService, SenhaService senhaService,
            CodigoDaTurmaLembrado codigoLembrado, AutenticacaoProgramatica autenticacaoProgramatica, Clock clock) {
        this.turmaService = turmaService;
        this.alunoService = alunoService;
        this.senhaService = senhaService;
        this.codigoLembrado = codigoLembrado;
        this.autenticacaoProgramatica = autenticacaoProgramatica;
        this.clock = clock;
    }

    @GetMapping
    String codigo(HttpServletRequest request) {
        return codigoLembrado.valido(request) ? REDIRECT_LISTA : "acesso/codigo";
    }

    @PostMapping
    String validarCodigo(@RequestParam(defaultValue = "") String codigo, HttpServletRequest request,
            HttpServletResponse response, Model model) {
        if (!turmaService.codigoConfere(codigo)) {
            model.addAttribute("erros", List.of("Código da turma inválido. Confira com o professor."));
            return "acesso/codigo";
        }
        codigoLembrado.lembrar(codigo, request, response);
        return REDIRECT_LISTA;
    }

    @GetMapping("/alunos")
    String alunos(HttpServletRequest request, Model model) {
        if (!codigoLembrado.valido(request)) {
            return REDIRECT_CODIGO;
        }
        model.addAttribute("turma", turmaService.obter().getNome());
        model.addAttribute("alunos", alunoService.listarParaAcesso());
        return "acesso/alunos";
    }

    @GetMapping("/alunos/{id}/entrar")
    String entrar(@PathVariable UUID id, HttpServletRequest request, Model model) {
        if (!codigoLembrado.valido(request)) {
            return REDIRECT_CODIGO;
        }
        Optional<AlunoParaAcesso> aluno = alunoService.buscarParaAcesso(id);
        if (aluno.isEmpty()) {
            return REDIRECT_LISTA;
        }
        if (!aluno.get().contaAtivada()) {
            return "redirect:/acesso/alunos/" + id + "/primeiro-acesso";
        }
        model.addAttribute("aluno", aluno.get());
        return "acesso/entrar";
    }

    @GetMapping("/alunos/{id}/primeiro-acesso")
    String primeiroAcesso(@PathVariable UUID id, HttpServletRequest request, Model model) {
        if (!codigoLembrado.valido(request)) {
            return REDIRECT_CODIGO;
        }
        Optional<AlunoParaAcesso> aluno = alunoService.buscarParaAcesso(id);
        if (aluno.isEmpty()) {
            return REDIRECT_LISTA;
        }
        if (aluno.get().contaAtivada()) {
            return "redirect:/acesso/alunos/" + id + "/entrar";
        }
        model.addAttribute("aluno", aluno.get());
        return "acesso/primeiro-acesso";
    }

    @PostMapping("/alunos/{id}/primeiro-acesso")
    String criarSenha(@PathVariable UUID id, @Valid @ModelAttribute("form") SenhaNovaForm form,
            BindingResult validacao, HttpServletRequest request, HttpServletResponse response, Model model,
            RedirectAttributes redirect) {
        if (!codigoLembrado.valido(request)) {
            return REDIRECT_CODIGO;
        }
        Optional<AlunoParaAcesso> aluno = alunoService.buscarParaAcesso(id);
        if (aluno.isEmpty()) {
            return REDIRECT_LISTA;
        }
        if (validacao.hasErrors()) {
            model.addAttribute("aluno", aluno.get());
            model.addAttribute("erros", MensagensDeValidacao.de(validacao));
            return "acesso/primeiro-acesso";
        }
        return senhaService.definirNoPrimeiroAcesso(id, form.senha())
                .map(alunoAtivado -> {
                    autenticacaoProgramatica.autenticar(
                            UsuarioAutenticado.de(alunoAtivado, clock.instant()), request, response);
                    redirect.addFlashAttribute("sucesso", "Senha criada! Guarde-a bem: você vai usá-la nas provas.");
                    return "redirect:/aluno";
                })
                .orElseGet(() -> {
                    // RN-25: outra pessoa ativou esta conta antes (ou ela foi desativada nesse meio-tempo)
                    redirect.addFlashAttribute("erros",
                            List.of("Esta conta já tem senha. Se não foi você, avise o professor."));
                    return "redirect:/acesso/alunos/" + id + "/entrar";
                });
    }
}
