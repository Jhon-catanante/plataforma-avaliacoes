package br.com.plataformaavaliacoes;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class SegurancaWebIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void healthCheckEhPublico() {
        assertThat(mvc.get().uri("/actuator/health")).hasStatusOk();
    }

    @Test
    void paginaDeLoginEhPublica() {
        assertThat(mvc.get().uri("/login"))
                .hasStatusOk()
                .hasViewName("login");
    }

    @Test
    void rotaProtegidaRedirecionaVisitanteParaLogin() {
        assertThat(mvc.get().uri("/"))
                .hasStatus(HttpStatus.FOUND)
                .redirectedUrl().endsWith("/login");
    }

    @Test
    @WithMockUser
    void usuarioAutenticadoAcessaInicio() {
        assertThat(mvc.get().uri("/"))
                .hasStatusOk()
                .hasViewName("inicio");
    }

    @Test
    void postSemTokenCsrfEhRecusado() {
        assertThat(mvc.post().uri("/login").param("email", "a@a.com").param("password", "x"))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void credenciaisInvalidasVoltamParaLoginComErro() {
        assertThat(mvc.post().uri("/login").with(csrf()).param("email", "inexistente@a.com").param("password", "x"))
                .hasStatus(HttpStatus.FOUND)
                .redirectedUrl().isEqualTo("/login?error");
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
