package br.com.plataformaavaliacoes.aluno;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class AreaDoAlunoController {

    /** Página inicial do aluno. As avaliações disponíveis entram na etapa de aplicações (RF-15). */
    @GetMapping("/aluno")
    String inicio() {
        return "aluno/inicio";
    }
}
