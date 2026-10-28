package br.com.plataformaavaliacoes.compartilhado;

import java.time.ZoneId;

/** RNF-04: datas são armazenadas em UTC e exibidas no horário de Brasília. */
public final class Fuso {

    public static final ZoneId EXIBICAO = ZoneId.of("America/Sao_Paulo");

    private Fuso() {
    }
}
