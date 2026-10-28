package br.com.plataformaavaliacoes.acesso;

import java.time.Duration;
import java.util.Arrays;
import java.util.Optional;

import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

import br.com.plataformaavaliacoes.turma.TurmaService;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Lembra no navegador o código da turma já validado, para o aluno não digitá-lo a cada acesso.
 * O cookie guarda o próprio código e é revalidado a cada uso: gerar um novo código invalida todos (RN-28).
 */
@Component
class CodigoDaTurmaLembrado {

    static final String NOME_COOKIE = "turma_acesso";
    private static final Duration VALIDADE = Duration.ofDays(180);

    private final TurmaService turmaService;

    CodigoDaTurmaLembrado(TurmaService turmaService) {
        this.turmaService = turmaService;
    }

    boolean valido(HttpServletRequest request) {
        return lerCookie(request).map(turmaService::codigoConfere).orElse(false);
    }

    void lembrar(String codigo, HttpServletRequest request, HttpServletResponse response) {
        ResponseCookie cookie = ResponseCookie.from(NOME_COOKIE, codigo.strip().toUpperCase())
                .path("/acesso")
                .maxAge(VALIDADE)
                .httpOnly(true)
                .secure(request.isSecure())
                .sameSite("Lax")
                .build();
        response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    }

    private static Optional<String> lerCookie(HttpServletRequest request) {
        Cookie[] cookies = request.getCookies();
        if (cookies == null) {
            return Optional.empty();
        }
        return Arrays.stream(cookies)
                .filter(cookie -> NOME_COOKIE.equals(cookie.getName()))
                .map(Cookie::getValue)
                .findFirst();
    }
}
