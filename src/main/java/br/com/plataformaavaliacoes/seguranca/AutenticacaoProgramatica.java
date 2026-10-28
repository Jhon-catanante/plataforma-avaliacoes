package br.com.plataformaavaliacoes.seguranca;

import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.context.SecurityContextHolderStrategy;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Component;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Autentica o usuário sem passar pelo formulário de login (após o primeiro acesso do aluno ou após a troca
 * de senha). Renova o id da sessão para evitar fixação de sessão, como o login normal faz.
 */
@Component
public class AutenticacaoProgramatica {

    private final SecurityContextHolderStrategy contextHolderStrategy = SecurityContextHolder.getContextHolderStrategy();
    private final SecurityContextRepository contextRepository = new HttpSessionSecurityContextRepository();

    public void autenticar(UsuarioAutenticado usuario, HttpServletRequest request, HttpServletResponse response) {
        if (request.getSession(false) != null) {
            request.changeSessionId();
        }
        usuario.eraseCredentials();

        SecurityContext contexto = contextHolderStrategy.createEmptyContext();
        contexto.setAuthentication(
                UsernamePasswordAuthenticationToken.authenticated(usuario, null, usuario.getAuthorities()));
        contextHolderStrategy.setContext(contexto);
        contextRepository.saveContext(contexto, request, response);
    }
}
