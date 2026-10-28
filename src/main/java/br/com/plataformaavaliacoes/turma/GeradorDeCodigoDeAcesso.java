package br.com.plataformaavaliacoes.turma;

import java.security.SecureRandom;

import org.springframework.stereotype.Component;

/**
 * Gera códigos fáceis de ditar em sala: sem caracteres ambíguos (0/O, 1/I/L).
 * 6 caracteres de um alfabeto de 31 símbolos ≈ 887 milhões de combinações.
 */
@Component
class GeradorDeCodigoDeAcesso {

    private static final char[] ALFABETO = "ABCDEFGHJKMNPQRSTUVWXYZ23456789".toCharArray();
    private static final int TAMANHO = 6;

    private final SecureRandom random = new SecureRandom();

    String gerar() {
        char[] codigo = new char[TAMANHO];
        for (int i = 0; i < TAMANHO; i++) {
            codigo[i] = ALFABETO[random.nextInt(ALFABETO.length)];
        }
        return new String(codigo);
    }
}
