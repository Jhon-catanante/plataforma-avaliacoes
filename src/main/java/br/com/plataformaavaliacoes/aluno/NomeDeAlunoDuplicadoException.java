package br.com.plataformaavaliacoes.aluno;

public class NomeDeAlunoDuplicadoException extends RuntimeException {

    public NomeDeAlunoDuplicadoException(String nome) {
        super("Já existe um aluno chamado \"" + nome + "\".");
    }
}
