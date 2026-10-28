package br.com.plataformaavaliacoes.turma;

import java.util.List;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import br.com.plataformaavaliacoes.aluno.AlunoService;

/** Painel do professor e configuração da turma única (RF-01). */
@Controller
class PainelProfessorController {

    private static final int TAMANHO_MAXIMO_NOME_TURMA = 80;

    private final TurmaService turmaService;
    private final AlunoService alunoService;

    PainelProfessorController(TurmaService turmaService, AlunoService alunoService) {
        this.turmaService = turmaService;
        this.alunoService = alunoService;
    }

    @GetMapping("/professor")
    String painel(Model model) {
        model.addAttribute("turma", turmaService.obter());
        model.addAttribute("totalAlunos", alunoService.contarAtivos());
        model.addAttribute("contasAtivadas", alunoService.contarAtivosComContaAtivada());
        return "professor/painel";
    }

    @PutMapping("/professor/turma")
    String renomear(@RequestParam(defaultValue = "") String nome, RedirectAttributes redirect) {
        String nomeLimpo = nome.strip();
        if (nomeLimpo.isEmpty() || nomeLimpo.length() > TAMANHO_MAXIMO_NOME_TURMA) {
            redirect.addFlashAttribute("erros", List.of("O nome da turma deve ter entre 1 e 80 caracteres."));
        } else {
            turmaService.renomear(nomeLimpo);
            redirect.addFlashAttribute("sucesso", "Nome da turma atualizado.");
        }
        return "redirect:/professor";
    }

    @PostMapping("/professor/turma/codigo")
    String gerarNovoCodigo(RedirectAttributes redirect) {
        String novoCodigo = turmaService.gerarNovoCodigo();
        redirect.addFlashAttribute("sucesso",
                "Novo código gerado: " + novoCodigo + ". O código anterior não funciona mais.");
        return "redirect:/professor";
    }
}
