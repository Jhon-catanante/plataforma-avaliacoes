package br.com.plataformaavaliacoes.seguranca;

import java.io.IOException;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.web.DefaultRedirectStrategy;
import org.springframework.security.web.RedirectStrategy;
import org.springframework.security.web.authentication.AuthenticationFailureHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Devolve cada perfil à sua tela de login. A mensagem não revela se o usuário existe. */
class FalhaDeLoginHandler implements AuthenticationFailureHandler {

    private final RedirectStrategy redirectStrategy = new DefaultRedirectStrategy();

    @Override
    public void onAuthenticationFailure(HttpServletRequest request, HttpServletResponse response,
            AuthenticationException exception) throws IOException {
        String motivo = exception instanceof LockedException ? "bloqueado" : "erro";
        String destino = LoginDeUsuario.comoIdDeAluno(request.getParameter(SecurityConfig.PARAMETRO_LOGIN))
                .map(id -> "/acesso/alunos/" + id + "/entrar?" + motivo)
                .orElse("/login/professor?" + motivo);
        redirectStrategy.sendRedirect(request, response, destino);
    }
}
