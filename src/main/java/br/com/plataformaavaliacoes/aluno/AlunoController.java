package br.com.plataformaavaliacoes.aluno;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.plataformaavaliacoes.compartilhado.MensagensDeValidacao;
import jakarta.validation.Valid;

/** CRUD de alunos pelo professor (RF-02, RF-04). Acesso restrito ao perfil PROFESSOR no SecurityConfig. */
@Controller
@RequestMapping("/professor/alunos")
class AlunoController {

    private final AlunoService alunoService;

    AlunoController(AlunoService alunoService) {
        this.alunoService = alunoService;
    }

    @GetMapping
    String listar(Model model) {
        model.addAttribute("alunos", alunoService.listar());
        return "professor/alunos";
    }

    @PostMapping
    String adicionarEmLote(@RequestParam(defaultValue = "") String nomes, RedirectAttributes redirect) {
        try {
            redirect.addFlashAttribute("importacao", alunoService.adicionarEmLote(nomes));
        } catch (IllegalArgumentException e) {
            redirect.addFlashAttribute("erros", List.of(e.getMessage()));
        }
        return "redirect:/professor/alunos";
    }

    @GetMapping("/{id}/editar")
    String editar(@PathVariable UUID id, Model model) {
        model.addAttribute("aluno", alunoService.buscarResumo(id));
        return "professor/aluno-editar";
    }

    @PutMapping("/{id}")
    String renomear(@PathVariable UUID id, @Valid @ModelAttribute("form") NomeDeAlunoForm form,
            BindingResult validacao, Model model, RedirectAttributes redirect) {
        if (!validacao.hasErrors()) {
            try {
                alunoService.renomear(id, form.nome());
                redirect.addFlashAttribute("sucesso", "Nome atualizado.");
                return "redirect:/professor/alunos";
            } catch (NomeDeAlunoDuplicadoException e) {
                model.addAttribute("erros", List.of(e.getMessage()));
            }
        } else {
            model.addAttribute("erros", MensagensDeValidacao.de(validacao));
        }
        model.addAttribute("aluno", alunoService.buscarResumo(id));
        return "professor/aluno-editar";
    }

    @DeleteMapping("/{id}")
    String desativar(@PathVariable UUID id, RedirectAttributes redirect) {
        alunoService.desativar(id);
        redirect.addFlashAttribute("sucesso", "Aluno desativado. Ele não consegue mais entrar.");
        return "redirect:/professor/alunos";
    }

    @PostMapping("/{id}/reativar")
    String reativar(@PathVariable UUID id, RedirectAttributes redirect) {
        alunoService.reativar(id);
        redirect.addFlashAttribute("sucesso", "Aluno reativado.");
        return "redirect:/professor/alunos";
    }

    @PostMapping("/{id}/senha")
    String resetarSenha(@PathVariable UUID id, RedirectAttributes redirect) {
        alunoService.resetarSenha(id);
        redirect.addFlashAttribute("sucesso",
                "Senha resetada. No próximo acesso, o aluno cria uma nova senha usando o código da turma.");
        return "redirect:/professor/alunos";
    }
}
