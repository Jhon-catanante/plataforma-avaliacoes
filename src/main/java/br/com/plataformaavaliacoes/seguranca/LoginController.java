package br.com.plataformaavaliacoes.seguranca;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
class LoginController {

    /** Tela inicial de acesso: aluno (fluxo por código da turma) ou professor. */
    @GetMapping("/login")
    String login() {
        return "login";
    }

    @GetMapping("/login/professor")
    String loginProfessor() {
        return "login-professor";
    }
}
