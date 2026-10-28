package br.com.plataformaavaliacoes.usuario;

import java.nio.charset.StandardCharsets;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** RN-26: 8 a 64 caracteres, até 72 bytes (limite do BCrypt), sem regras de composição. */
public record SenhaNovaForm(
        @NotBlank(message = "Informe a senha.")
        @Size(min = 8, max = 64, message = "A senha deve ter entre 8 e 64 caracteres.")
        String senha,
        String confirmacao) {

    static final int LIMITE_BYTES_BCRYPT = 72;

    @AssertTrue(message = "A confirmação não confere com a senha.")
    public boolean isConfirmacaoConfere() {
        return senha == null || senha.equals(confirmacao);
    }

    @AssertTrue(message = "A senha tem caracteres especiais demais; use uma senha mais curta.")
    public boolean isDentroDoLimiteDoHash() {
        return senha == null || senha.getBytes(StandardCharsets.UTF_8).length <= LIMITE_BYTES_BCRYPT;
    }
}
