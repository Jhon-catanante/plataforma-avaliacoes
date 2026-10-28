package br.com.plataformaavaliacoes.usuario;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.Instant;

import org.junit.jupiter.api.Test;

class UsuarioTest {

    private static final Instant AGORA = Instant.parse("2026-03-10T12:00:00Z");

    @Test
    void normalizaEspacosDoNome() {
        assertThat(Usuario.novoAluno("  Ana \t  Maria   Souza ").getNome()).isEqualTo("Ana Maria Souza");
    }

    @Test
    void alunoNasceSemSenhaEProfessorNasceComTrocaObrigatoria() {
        assertThat(Usuario.novoAluno("Ana").possuiSenha()).isFalse();

        Usuario professor = Usuario.novoProfessor("Prof", " Prof@Escola.com ", "{bcrypt}hash", AGORA);
        assertThat(professor.isTrocaSenhaObrigatoria()).isTrue();
        assertThat(professor.getEmail()).isEqualTo("prof@escola.com");
    }

    @Test
    void definirSenhaRemoveTrocaObrigatoriaEBloqueio() {
        Usuario professor = Usuario.novoProfessor("Prof", "prof@escola.com", "{bcrypt}hash", AGORA);

        professor.definirSenha("{bcrypt}novo", AGORA);

        assertThat(professor.isTrocaSenhaObrigatoria()).isFalse();
        assertThat(professor.getSenhaDefinidaEm()).isEqualTo(AGORA);
        assertThat(professor.estaBloqueadoEm(AGORA)).isFalse();
    }

    @Test
    void resetarSenhaSoValeParaAluno() {
        Usuario aluno = Usuario.novoAluno("Ana");
        aluno.definirSenha("{bcrypt}hash", AGORA);

        aluno.resetarSenha();

        assertThat(aluno.possuiSenha()).isFalse();
        assertThat(aluno.getSenhaDefinidaEm()).isNull();
        assertThatThrownBy(() -> Usuario.novoProfessor("Prof", "p@e.com", "{bcrypt}hash", AGORA).resetarSenha())
                .isInstanceOf(IllegalStateException.class);
    }
}
