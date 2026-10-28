package br.com.plataformaavaliacoes.seguranca;

import java.io.IOException;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.filter.OncePerRequestFilter;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/** Enquanto a troca de senha for obrigatória, o usuário só acessa a tela de troca e o logout. */
class TrocaDeSenhaObrigatoriaFilter extends OncePerRequestFilter {

    static final String ROTA_TROCA_DE_SENHA = "/conta/senha";

    private static final List<String> PREFIXOS_LIBERADOS =
            List.of(ROTA_TROCA_DE_SENHA, "/logout", "/css/", "/js/", "/img/", "/favicon.ico", "/error");

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao != null
                && autenticacao.getPrincipal() instanceof UsuarioAutenticado usuario
                && usuario.isTrocaSenhaObrigatoria()
                && !liberado(request)) {
            response.sendRedirect(request.getContextPath() + ROTA_TROCA_DE_SENHA);
            return;
        }
        chain.doFilter(request, response);
    }

    private static boolean liberado(HttpServletRequest request) {
        String caminho = request.getRequestURI().substring(request.getContextPath().length());
        return PREFIXOS_LIBERADOS.stream().anyMatch(caminho::startsWith);
    }
}
