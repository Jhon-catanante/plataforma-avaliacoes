package br.com.plataformaavaliacoes.acesso;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

import br.com.plataformaavaliacoes.DadosDeTeste;
import br.com.plataformaavaliacoes.TesteDeIntegracao;
import br.com.plataformaavaliacoes.aluno.AlunoService;
import br.com.plataformaavaliacoes.turma.TurmaService;
import br.com.plataformaavaliacoes.usuario.SenhaService;
import br.com.plataformaavaliacoes.usuario.Usuario;
import jakarta.servlet.http.Cookie;

@TesteDeIntegracao
class AcessoAlunoIntegrationTest {

    private static final String NOVA_SENHA = "meugatopreto";

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private DadosDeTeste dados;

    @Autowired
    private TurmaService turmaService;

    @Autowired
    private AlunoService alunoService;

    @Autowired
    private SenhaService senhaService;

    @BeforeEach
    void limpar() {
        dados.limpar();
    }

    @Test
    void listaDeNomesNaoApareceSemOCodigoDaTurma() {
        dados.alunoSemSenha("Ana Souza");

        assertThat(mvc.get().uri("/acesso/alunos")).redirectedUrl().isEqualTo("/acesso");
        assertThat(mvc.get().uri("/acesso/alunos").cookie(new Cookie(CodigoDaTurmaLembrado.NOME_COOKIE, "ERRADO")))
                .redirectedUrl().isEqualTo("/acesso");
    }

    @Test
    void codigoIncorretoMostraErroENaoGuardaCookie() {
        MvcTestResult resultado = mvc.post().uri("/acesso").with(csrf()).param("codigo", "ZZZZZZ").exchange();

        assertThat(resultado).hasStatusOk().bodyText().contains("Código da turma inválido");
        assertThat(resultado).cookies().doesNotContainCookie(CodigoDaTurmaLembrado.NOME_COOKIE);
    }

    @Test
    void codigoCorretoDigitadoEmMinusculasEhLembradoEmCookieHttpOnly() {
        String codigo = turmaService.obter().getCodigoAcesso();

        MvcTestResult resultado = mvc.post().uri("/acesso").with(csrf())
                .param("codigo", "  " + codigo.toLowerCase() + " ").exchange();

        assertThat(resultado).redirectedUrl().isEqualTo("/acesso/alunos");
        assertThat(resultado.getResponse().getHeader("Set-Cookie"))
                .startsWith(CodigoDaTurmaLembrado.NOME_COOKIE + "=" + codigo)
                .contains("Path=/acesso", "HttpOnly", "SameSite=Lax");
    }

    @Test
    void listaMostraSomenteAlunosAtivos() {
        dados.alunoSemSenha("Ana Souza");
        Usuario inativo = dados.alunoSemSenha("Bruno Lima");
        alunoService.desativar(inativo.getId());

        assertThat(mvc.get().uri("/acesso/alunos").cookie(codigoValido()))
                .hasStatusOk().bodyText().contains("Ana Souza").doesNotContain("Bruno Lima");
    }

    @Test
    void primeiroAcessoCriaASenhaEJaEntraNaAreaDoAluno() {
        Usuario aluno = dados.alunoSemSenha("Ana Souza");

        MvcTestResult resultado = criarSenha(aluno, NOVA_SENHA, NOVA_SENHA, codigoValido());

        assertThat(resultado).redirectedUrl().isEqualTo("/aluno");
        assertThat(resultado).matches(authenticated().withRoles("ALUNO"));
        assertThat(dados.senhaConfere(aluno.getId(), NOVA_SENHA)).isTrue();
        assertThat(mvc.get().uri("/aluno").session(sessao(resultado))).hasStatusOk().bodyText().contains("Ana Souza");
    }

    @Test
    void primeiroAcessoSemCodigoDaTurmaEhRecusado() {
        Usuario aluno = dados.alunoSemSenha("Ana Souza");

        assertThat(criarSenha(aluno, NOVA_SENHA, NOVA_SENHA, null)).redirectedUrl().isEqualTo("/acesso");
        assertThat(dados.recarregar(aluno.getId()).possuiSenha()).isFalse();
    }

    @Test
    void primeiroAcessoNaoSobrescreveSenhaDeContaJaAtivada() {
        Usuario aluno = dados.alunoComSenha("Ana Souza");

        MvcTestResult resultado = criarSenha(aluno, "senha-do-intruso", "senha-do-intruso", codigoValido());

        assertThat(resultado).matches(unauthenticated());
        assertThat(resultado).redirectedUrl().isEqualTo("/acesso/alunos/" + aluno.getId() + "/entrar");
        assertThat(dados.senhaConfere(aluno.getId(), DadosDeTeste.SENHA)).isTrue();
    }

    @Test
    void somenteAPrimeiraAtivacaoDaContaVence() {
        Usuario aluno = dados.alunoSemSenha("Ana Souza");

        assertThat(senhaService.definirNoPrimeiroAcesso(aluno.getId(), "primeira-senha")).isPresent();
        assertThat(senhaService.definirNoPrimeiroAcesso(aluno.getId(), "segunda-senha")).isEmpty();
        assertThat(dados.senhaConfere(aluno.getId(), "primeira-senha")).isTrue();
    }

    @Test
    void primeiroAcessoValidaASenha() {
        Usuario aluno = dados.alunoSemSenha("Ana Souza");

        assertThat(criarSenha(aluno, "curta", "curta", codigoValido()))
                .hasStatusOk().bodyText().contains("A senha deve ter entre 8 e 64 caracteres.");
        assertThat(criarSenha(aluno, NOVA_SENHA, "outra-coisa", codigoValido()))
                .hasStatusOk().bodyText().contains("A confirmação não confere com a senha.");
        assertThat(dados.recarregar(aluno.getId()).possuiSenha()).isFalse();
    }

    @Test
    void alunoComSenhaEntraPeloNomeEscolhido() {
        Usuario aluno = dados.alunoComSenha("Ana Souza");

        assertThat(mvc.get().uri("/acesso/alunos/{id}/entrar", aluno.getId()).cookie(codigoValido()))
                .hasStatusOk().bodyText().contains("Ana Souza");

        MvcTestResult login = entrar(aluno, DadosDeTeste.SENHA);
        assertThat(login).matches(authenticated().withRoles("ALUNO"));
        assertThat(mvc.get().uri("/").session(sessao(login))).redirectedUrl().isEqualTo("/aluno");
    }

    @Test
    void contaSemSenhaEhLevadaAoPrimeiroAcesso() {
        Usuario aluno = dados.alunoSemSenha("Ana Souza");

        assertThat(mvc.get().uri("/acesso/alunos/{id}/entrar", aluno.getId()).cookie(codigoValido()))
                .redirectedUrl().isEqualTo("/acesso/alunos/" + aluno.getId() + "/primeiro-acesso");
    }

    @Test
    void senhaIncorretaVoltaParaATelaDoAluno() {
        Usuario aluno = dados.alunoComSenha("Ana Souza");

        MvcTestResult login = entrar(aluno, "senha-errada");

        assertThat(login).matches(unauthenticated());
        assertThat(login).redirectedUrl().isEqualTo("/acesso/alunos/" + aluno.getId() + "/entrar?erro");
    }

    @Test
    void alunoDesativadoNaoEntra() {
        Usuario aluno = dados.alunoComSenha("Ana Souza");
        alunoService.desativar(aluno.getId());

        assertThat(entrar(aluno, DadosDeTeste.SENHA)).matches(unauthenticated());
    }

    @Test
    void alunoNaoAcessaAreaDoProfessor() {
        Usuario aluno = dados.alunoComSenha("Ana Souza");
        MockHttpSession sessao = sessao(entrar(aluno, DadosDeTeste.SENHA));

        assertThat(mvc.get().uri("/professor").session(sessao)).hasStatus(HttpStatus.FORBIDDEN);
        assertThat(mvc.post().uri("/professor/alunos").session(sessao).with(csrf()).param("nomes", "Intruso"))
                .hasStatus(HttpStatus.FORBIDDEN);
    }

    @Test
    void novoCodigoInvalidaOCodigoLembradoNosNavegadores() {
        Cookie codigoAntigo = codigoValido();

        turmaService.gerarNovoCodigo();

        assertThat(mvc.get().uri("/acesso/alunos").cookie(codigoAntigo)).redirectedUrl().isEqualTo("/acesso");
    }

    private Cookie codigoValido() {
        return new Cookie(CodigoDaTurmaLembrado.NOME_COOKIE, turmaService.obter().getCodigoAcesso());
    }

    private MvcTestResult criarSenha(Usuario aluno, String senha, String confirmacao, Cookie codigo) {
        var requisicao = mvc.post().uri("/acesso/alunos/{id}/primeiro-acesso", aluno.getId()).with(csrf())
                .param("senha", senha).param("confirmacao", confirmacao);
        if (codigo != null) {
            requisicao = requisicao.cookie(codigo);
        }
        return requisicao.exchange();
    }

    private MvcTestResult entrar(Usuario aluno, String senha) {
        return mvc.post().uri("/login").with(csrf())
                .param("login", aluno.getId().toString()).param("senha", senha).exchange();
    }

    private static MockHttpSession sessao(MvcTestResult resultado) {
        return (MockHttpSession) resultado.getRequest().getSession(false);
    }
}
