package br.com.plataformaavaliacoes.compartilhado;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import br.com.plataformaavaliacoes.seguranca.UsuarioAutenticado;

/** Disponibiliza o usuário logado a todos os templates (cabeçalho, menus). */
@ControllerAdvice
class UsuarioLogadoAdvice {

    @ModelAttribute("usuarioLogado")
    UsuarioAutenticado usuarioLogado(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return usuario;
    }
}
