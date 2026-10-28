package br.com.plataformaavaliacoes.compartilhado;

import java.util.List;

import org.springframework.context.support.DefaultMessageSourceResolvable;
import org.springframework.validation.BindingResult;

/** Mensagens de validação em lista simples para exibição no topo do formulário. */
public final class MensagensDeValidacao {

    private MensagensDeValidacao() {
    }

    public static List<String> de(BindingResult validacao) {
        return validacao.getAllErrors().stream()
                .map(DefaultMessageSourceResolvable::getDefaultMessage)
                .distinct()
                .sorted()
                .toList();
    }
}
