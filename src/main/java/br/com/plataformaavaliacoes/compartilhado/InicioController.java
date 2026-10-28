package br.com.plataformaavaliacoes.compartilhado;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import br.com.plataformaavaliacoes.usuario.Perfil;

@Controller
class InicioController {

    /** Cada perfil tem a sua área; a raiz apenas encaminha. */
    @GetMapping("/")
    String inicio(Authentication autenticacao) {
        boolean professor = autenticacao.getAuthorities().stream()
                .anyMatch(authority -> Perfil.PROFESSOR.authority().equals(authority.getAuthority()));
        return professor ? "redirect:/professor" : "redirect:/aluno";
    }
}
