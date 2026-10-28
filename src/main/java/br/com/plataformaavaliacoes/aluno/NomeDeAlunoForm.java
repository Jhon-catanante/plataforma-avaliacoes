package br.com.plataformaavaliacoes.aluno;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NomeDeAlunoForm(
        @NotBlank(message = "Informe o nome.")
        @Size(max = AlunoService.TAMANHO_MAXIMO_NOME, message = "O nome deve ter no máximo 120 caracteres.")
        String nome) {
}
