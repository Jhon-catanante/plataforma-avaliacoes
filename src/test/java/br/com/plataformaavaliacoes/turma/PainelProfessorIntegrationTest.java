package br.com.plataformaavaliacoes.turma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import br.com.plataformaavaliacoes.DadosDeTeste;
import br.com.plataformaavaliacoes.TesteDeIntegracao;

@TesteDeIntegracao
class PainelProfessorIntegrationTest {

    @Autowired
    private MockMvcTester mvc;

    @Autowired
    private DadosDeTeste dados;

    @Autowired
    private TurmaService turmaService;

    private RequestPostProcessor professor;

    @BeforeEach
    void preparar() {
        dados.limpar();
        professor = user(dados.autenticado(dados.professor("prof@teste.local", false)));
    }

    @Test
    void painelExibeCodigoDeAcessoEContasAtivadas() {
        dados.alunoSemSenha("Ana Souza");
        dados.alunoComSenha("Bruno Lima");

        assertThat(mvc.get().uri("/professor").with(professor))
                .hasStatusOk()
                .model().containsEntry("totalAlunos", 2L).containsEntry("contasAtivadas", 1L);
        assertThat(mvc.get().uri("/professor").with(professor))
                .bodyText().contains(turmaService.obter().getCodigoAcesso());
    }

    @Test
    void gerarNovoCodigoSubstituiOAnterior() {
        String anterior = turmaService.obter().getCodigoAcesso();

        assertThat(mvc.post().uri("/professor/turma/codigo").with(professor).with(csrf()))
                .redirectedUrl().isEqualTo("/professor");

        String novo = turmaService.obter().getCodigoAcesso();
        assertThat(novo).isNotEqualTo(anterior).matches("[A-HJ-NP-Z2-9]{6}");
        assertThat(turmaService.codigoConfere(anterior)).isFalse();
        assertThat(turmaService.codigoConfere(novo)).isTrue();
    }

    @Test
    void renomeiaTurmaEValidaTamanho() {
        assertThat(mvc.put().uri("/professor/turma").with(professor).with(csrf()).param("nome", "  3º DS  "))
                .redirectedUrl().isEqualTo("/professor");
        assertThat(turmaService.obter().getNome()).isEqualTo("3º DS");

        mvc.put().uri("/professor/turma").with(professor).with(csrf()).param("nome", "   ").exchange();
        assertThat(turmaService.obter().getNome()).isEqualTo("3º DS");
    }
}
