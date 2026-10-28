package br.com.plataformaavaliacoes.usuario;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.Set;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;
import jakarta.validation.ValidatorFactory;

class SenhaNovaFormTest {

    private static ValidatorFactory fabrica;
    private static Validator validator;

    @BeforeAll
    static void criarValidador() {
        fabrica = Validation.buildDefaultValidatorFactory();
        validator = fabrica.getValidator();
    }

    @AfterAll
    static void fecharValidador() {
        fabrica.close();
    }

    @Test
    void aceitaFraseSimplesSemRegrasDeComposicao() {
        assertThat(validar("meugatopreto", "meugatopreto")).isEmpty();
    }

    @Test
    void recusaMenosDe8EMaisDe64Caracteres() {
        assertThat(validar("1234567", "1234567")).hasSize(1);
        assertThat(validar("a".repeat(65), "a".repeat(65))).isNotEmpty();
        assertThat(validar("a".repeat(64), "a".repeat(64))).isEmpty();
    }

    @Test
    void recusaConfirmacaoDiferente() {
        assertThat(validar("meugatopreto", "meugatobranco"))
                .extracting(ConstraintViolation::getMessage)
                .containsExactly("A confirmação não confere com a senha.");
    }

    @Test
    void recusaSenhaQueUltrapassaOLimiteDeBytesDoBcrypt() {
        String senhaComAcentos = "ç".repeat(40); // 40 caracteres, mas 80 bytes em UTF-8

        assertThat(validar(senhaComAcentos, senhaComAcentos))
                .extracting(ConstraintViolation::getPropertyPath)
                .extracting(Object::toString)
                .containsExactly("dentroDoLimiteDoHash");
    }

    private static Set<ConstraintViolation<SenhaNovaForm>> validar(String senha, String confirmacao) {
        return validator.validate(new SenhaNovaForm(senha, confirmacao));
    }
}
