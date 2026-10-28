package br.com.plataformaavaliacoes.aluno;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.servlet.request.RequestPostProcessor;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import br.com.plataformaavaliacoes.DadosDeTeste;
import br.com.plataformaavaliacoes.TesteDeIntegracao;
import br.com.plataformaavaliacoes.usuario.Usuario;

@TesteDeIntegracao
class GestaoDeAlunosIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private DadosDeTeste dados;

    @Autowired
    private AlunoService alunoService;

    private RequestPostProcessor professor;

    @BeforeEach
    void preparar() {
        dados.limpar();
        professor = user(dados.autenticado(dados.professor("prof@teste.local", false)));
    }

    @Test
    void adicionaEmLoteNormalizandoEspacosEIgnorandoRepetidos() {
        dados.alunoSemSenha("Carla Dias");

        assertThat(mvc.post().uri("/professor/alunos").with(professor).with(csrf())
                .param("nomes", "  Ana   Souza \n\nBruno Lima\nana souza\nCARLA DIAS\n"))
                .redirectedUrl().isEqualTo("/professor/alunos");

        assertThat(alunoService.listar()).extracting(AlunoResumo::nome)
                .containsExactly("Ana Souza", "Bruno Lima", "Carla Dias");
    }

    @Test
    void resultadoDoLoteInformaAdicionadosRepetidosEInvalidos() {
        dados.alunoSemSenha("Carla Dias");

        ResultadoImportacao resultado = alunoService.adicionarEmLote(
                "Ana Souza\nCarla Dias\n" + "x".repeat(AlunoService.TAMANHO_MAXIMO_NOME + 1));

        assertThat(resultado.adicionados()).containsExactly("Ana Souza");
        assertThat(resultado.jaExistentes()).containsExactly("Carla Dias");
        assertThat(resultado.invalidos()).hasSize(1);
    }

    @Test
    void listaExibeSituacaoDeCadaConta() {
        dados.alunoSemSenha("Ana Souza");
        dados.alunoComSenha("Bruno Lima");

        assertThat(mvc.get().uri("/professor/alunos").with(professor))
                .hasStatusOk().bodyText()
                .contains("Ana Souza", "aguardando primeiro acesso", "Bruno Lima", "ativada em");
    }

    @Test
    void renomeiaAluno() {
        Usuario aluno = dados.alunoSemSenha("Ana Sousa");

        assertThat(mvc.put().uri("/professor/alunos/{id}", aluno.getId()).with(professor).with(csrf())
                .param("nome", "Ana Souza"))
                .redirectedUrl().isEqualTo("/professor/alunos");
        assertThat(dados.recarregar(aluno.getId()).getNome()).isEqualTo("Ana Souza");
    }

    @Test
    void naoPermiteRenomearParaNomeDeOutroAluno() {
        dados.alunoSemSenha("Ana Souza");
        Usuario outro = dados.alunoSemSenha("Bruno Lima");

        assertThat(mvc.put().uri("/professor/alunos/{id}", outro.getId()).with(professor).with(csrf())
                .param("nome", "ana souza"))
                .hasStatusOk().bodyText().contains("Já existe um aluno chamado");
        assertThat(dados.recarregar(outro.getId()).getNome()).isEqualTo("Bruno Lima");
    }

    @Test
    void desativaEReativaAluno() {
        Usuario aluno = dados.alunoComSenha("Ana Souza");

        assertThat(mvc.delete().uri("/professor/alunos/{id}", aluno.getId()).with(professor).with(csrf()))
                .redirectedUrl().isEqualTo("/professor/alunos");
        assertThat(dados.recarregar(aluno.getId()).isAtivo()).isFalse();

        assertThat(mvc.post().uri("/professor/alunos/{id}/reativar", aluno.getId()).with(professor).with(csrf()))
                .redirectedUrl().isEqualTo("/professor/alunos");
        assertThat(dados.recarregar(aluno.getId()).isAtivo()).isTrue();
    }

    @Test
    void formularioHtmlUsaOMetodoDeleteViaCampoOculto() {
        Usuario aluno = dados.alunoComSenha("Ana Souza");

        assertThat(mvc.post().uri("/professor/alunos/{id}", aluno.getId()).with(professor).with(csrf())
                .param("_method", "delete"))
                .redirectedUrl().isEqualTo("/professor/alunos");
        assertThat(dados.recarregar(aluno.getId()).isAtivo()).isFalse();
    }

    @Test
    void resetarSenhaDevolveAContaAoPrimeiroAcesso() {
        Usuario aluno = dados.alunoComSenha("Ana Souza");

        assertThat(mvc.post().uri("/professor/alunos/{id}/senha", aluno.getId()).with(professor).with(csrf()))
                .redirectedUrl().isEqualTo("/professor/alunos");

        Usuario recarregado = dados.recarregar(aluno.getId());
        assertThat(recarregado.possuiSenha()).isFalse();
        assertThat(recarregado.getSenhaDefinidaEm()).isNull();
    }

    @Test
    void alunoInexistenteRetorna404() {
        assertThat(mvc.get().uri("/professor/alunos/{id}/editar", UUID.randomUUID()).with(professor))
                .hasStatus(HttpStatus.NOT_FOUND);
    }

    @Test
    void professorNaoEhTratadoComoAluno() {
        Usuario outroProfessor = dados.professor("outro@teste.local", false);

        assertThat(mvc.post().uri("/professor/alunos/{id}/senha", outroProfessor.getId()).with(professor).with(csrf()))
                .hasStatus(HttpStatus.NOT_FOUND);
        assertThat(dados.recarregar(outroProfessor.getId()).possuiSenha()).isTrue();
    }
}
