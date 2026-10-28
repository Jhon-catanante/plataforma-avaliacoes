package br.com.plataformaavaliacoes.aluno;

import java.time.Instant;
import java.time.ZonedDateTime;
import java.util.UUID;

import br.com.plataformaavaliacoes.compartilhado.Fuso;
import br.com.plataformaavaliacoes.usuario.Usuario;

/** Visão do aluno para o professor. Não expõe hash de senha nem dados internos. */
public record AlunoResumo(UUID id, String nome, boolean ativo, boolean contaAtivada,
        ZonedDateTime senhaDefinidaEm, boolean bloqueado) {

    static AlunoResumo de(Usuario aluno, Instant agora) {
        ZonedDateTime senhaDefinidaEm = aluno.getSenhaDefinidaEm() == null
                ? null
                : aluno.getSenhaDefinidaEm().atZone(Fuso.EXIBICAO);
        return new AlunoResumo(aluno.getId(), aluno.getNome(), aluno.isAtivo(), aluno.possuiSenha(),
                senhaDefinidaEm, aluno.estaBloqueadoEm(agora));
    }
}
