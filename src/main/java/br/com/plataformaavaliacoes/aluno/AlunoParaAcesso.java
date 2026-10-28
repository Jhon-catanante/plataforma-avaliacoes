package br.com.plataformaavaliacoes.aluno;

import java.util.UUID;

import br.com.plataformaavaliacoes.usuario.Usuario;

/** O mínimo exibido na tela de entrada do aluno: nome e se a conta já tem senha. */
public record AlunoParaAcesso(UUID id, String nome, boolean contaAtivada) {

    static AlunoParaAcesso de(Usuario aluno) {
        return new AlunoParaAcesso(aluno.getId(), aluno.getNome(), aluno.possuiSenha());
    }
}
