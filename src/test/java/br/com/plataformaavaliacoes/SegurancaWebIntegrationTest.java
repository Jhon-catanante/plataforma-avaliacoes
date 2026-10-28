package br.com.plataformaavaliacoes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@TesteDeIntegracao
class SegurancaWebIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void healthCheckEhPublico() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }

    @Test
    void telasDeEntradaSaoPublicas() {
        assertThat(mvc.get().uri("/login")).hasStatusOk().hasViewName("login");
        assertThat(mvc.get().uri("/login/professor")).hasStatusOk().hasViewName("login-professor");
        assertThat(mvc.get().uri("/acesso")).hasStatusOk().hasViewName("acesso/codigo");
    }

    @Test
    void rotaProtegidaRedirecionaVisitanteParaLogin() {
        assertThat(mvc.get().uri("/professor"))
                .hasStatus(HttpStatus.FOUND)
                .redirectedUrl().endsWith("/login");
    }

    @Test
    void postSemTokenCsrfEhRecusado() {
        assertThat(mvc.post().uri("/login").param("login", "a@a.com").param("senha", "x"))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void credenciaisInvalidasVoltamParaLoginDoProfessorComErro() {
        assertThat(mvc.post().uri("/login").with(csrf()).param("login", "inexistente@a.com").param("senha", "x"))
                .hasStatus(HttpStatus.FOUND)
                .redirectedUrl().isEqualTo("/login/professor?erro");
    }

    @Test
    void respostasIncluemCabecalhosDeSeguranca() {
        MvcTestResult resultado = mvc.get().uri("/login").exchange();

        assertThat(resultado).headers()
                .hasValue("X-Frame-Options", "DENY")
                .hasValue("X-Content-Type-Options", "nosniff");
        assertThat(resultado.getResponse().getHeader("Content-Security-Policy"))
                .contains("default-src 'self'", "script-src 'self'", "frame-ancestors 'none'")
                .doesNotContain("unsafe-inline", "unsafe-eval");
    }
}
