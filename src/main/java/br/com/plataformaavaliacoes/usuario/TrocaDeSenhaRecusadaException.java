package br.com.plataformaavaliacoes.usuario;

public class TrocaDeSenhaRecusadaException extends RuntimeException {

    public TrocaDeSenhaRecusadaException(String mensagem) {
        super(mensagem);
    }
}
