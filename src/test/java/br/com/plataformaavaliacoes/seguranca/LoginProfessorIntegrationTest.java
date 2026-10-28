package br.com.plataformaavaliacoes.seguranca;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;

import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import br.com.plataformaavaliacoes.DadosDeTeste;
import br.com.plataformaavaliacoes.TesteDeIntegracao;
import br.com.plataformaavaliacoes.usuario.Usuario;

@TesteDeIntegracao
class LoginProfessorIntegrationTest {

    private static final String EMAIL = "prof@teste.local";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private DadosDeTeste dados;

    @BeforeEach
    void limpar() {
        dados.limpar();
    }

    @Test
    void professorEntraComEmailSemDiferenciarMaiusculasEVaiParaOPainel() {
        dados.professor(EMAIL, false);

        MvcTestResult login = entrar("PROF@Teste.Local", DadosDeTeste.SENHA);

        assertThat(login).matches(authenticated().withRoles("PROFESSOR"));
        assertThat(login).redirectedUrl().isEqualTo("/");
        assertThat(mvc.get().uri("/").session(sessao(login))).redirectedUrl().isEqualTo("/professor");
        assertThat(mvc.get().uri("/professor").session(sessao(login))).hasStatusOk().hasViewName("professor/painel");
    }

    @Test
    void senhaIncorretaVoltaParaLoginSemAutenticar() {
        dados.professor(EMAIL, false);

        MvcTestResult login = entrar(EMAIL, "senha-errada");

        assertThat(login).matches(unauthenticated());
        assertThat(login).redirectedUrl().isEqualTo("/login/professor?erro");
    }

    @Test
    void cincoFalhasBloqueiamAContaMesmoComSenhaCorretaAteOBloqueioExpirar() {
        Usuario professor = dados.professor(EMAIL, false);

        for (int i = 0; i < Usuario.LIMITE_TENTATIVAS_FALHAS; i++) {
            entrar(EMAIL, "senha-errada");
        }
        MvcTestResult durante = entrar(EMAIL, DadosDeTeste.SENHA);

        assertThat(durante).matches(unauthenticated());
        assertThat(durante).redirectedUrl().isEqualTo("/login/professor?bloqueado");

        dados.expirarBloqueio(professor.getId());
        assertThat(entrar(EMAIL, DadosDeTeste.SENHA)).matches(authenticated());
    }

    @Test
    void loginCorretoZeraAsFalhasAnteriores() {
        Usuario professor = dados.professor(EMAIL, false);
        for (int i = 0; i < Usuario.LIMITE_TENTATIVAS_FALHAS - 1; i++) {
            entrar(EMAIL, "senha-errada");
        }

        entrar(EMAIL, DadosDeTeste.SENHA);
        entrar(EMAIL, "senha-errada");

        assertThat(dados.recarregar(professor.getId()).estaBloqueadoEm(Instant.now())).isFalse();
        assertThat(entrar(EMAIL, DadosDeTeste.SENHA)).matches(authenticated());
    }

    @Test
    void trocaDeSenhaObrigatoriaBloqueiaANavegacaoAteSerConcluida() {
        Usuario professor = dados.professor(EMAIL, true);
        MockHttpSession sessao = sessao(entrar(EMAIL, DadosDeTeste.SENHA));

        assertThat(mvc.get().uri("/professor").session(sessao)).redirectedUrl().isEqualTo("/conta/senha");
        assertThat(mvc.get().uri("/conta/senha").session(sessao)).hasStatusOk();

        assertThat(mvc.post().uri("/conta/senha").session(sessao).with(csrf())
                .param("senhaAtual", DadosDeTeste.SENHA)
                .param("senha", "nova-senha-segura")
                .param("confirmacao", "nova-senha-segura"))
                .redirectedUrl().isEqualTo("/");

        assertThat(mvc.get().uri("/professor").session(sessao)).hasStatusOk();
        assertThat(dados.recarregar(professor.getId()).isTrocaSenhaObrigatoria()).isFalse();
        assertThat(dados.senhaConfere(professor.getId(), "nova-senha-segura")).isTrue();
    }

    @Test
    void trocaDeSenhaRecusaSenhaAtualIncorreta() {
        Usuario professor = dados.professor(EMAIL, false);

        assertThat(trocarSenha(professor, "senha-errada", "nova-senha-segura", "nova-senha-segura"))
                .hasStatusOk().bodyText().contains("A senha atual está incorreta.");
        assertThat(dados.senhaConfere(professor.getId(), DadosDeTeste.SENHA)).isTrue();
    }

    @Test
    void trocaDeSenhaRecusaNovaSenhaIgualAAtual() {
        Usuario professor = dados.professor(EMAIL, false);

        assertThat(trocarSenha(professor, DadosDeTeste.SENHA, DadosDeTeste.SENHA, DadosDeTeste.SENHA))
                .hasStatusOk().bodyText().contains("A nova senha deve ser diferente da atual.");
    }

    @Test
    void trocaDeSenhaRecusaSenhaCurtaEConfirmacaoDivergente() {
        Usuario professor = dados.professor(EMAIL, false);

        assertThat(trocarSenha(professor, DadosDeTeste.SENHA, "curta", "outra"))
                .hasStatusOk().bodyText()
                .contains("A senha deve ter entre 8 e 64 caracteres.", "A confirmação não confere com a senha.");
        assertThat(dados.senhaConfere(professor.getId(), DadosDeTeste.SENHA)).isTrue();
    }

    @Test
    void professorNaoAcessaAreaDoAluno() {
        MockHttpSession sessao = sessao(entrar(professorSemTroca(), DadosDeTeste.SENHA));

        assertThat(mvc.get().uri("/aluno").session(sessao)).hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void logoutEncerraASessao() {
        MockHttpSession sessao = sessao(entrar(professorSemTroca(), DadosDeTeste.SENHA));

        assertThat(mvc.post().uri("/logout").session(sessao).with(csrf())).redirectedUrl().isEqualTo("/login?saiu");
        assertThat(mvc.get().uri("/professor").session(sessao)).redirectedUrl().endsWith("/login");
    }

    private String professorSemTroca() {
        dados.professor(EMAIL, false);
        return EMAIL;
    }

    private MvcTestResult entrar(String email, String senha) {
        return mvc.post().uri("/login").with(csrf()).param("login", email).param("senha", senha).exchange();
    }

    private MvcTestResult trocarSenha(Usuario professor, String atual, String nova, String confirmacao) {
        return mvc.post().uri("/conta/senha")
                .with(user(dados.autenticado(professor)))
                .with(csrf())
                .param("senhaAtual", atual)
                .param("senha", nova)
                .param("confirmacao", confirmacao)
                .exchange();
    }

    private static MockHttpSession sessao(MvcTestResult resultado) {
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }
}
