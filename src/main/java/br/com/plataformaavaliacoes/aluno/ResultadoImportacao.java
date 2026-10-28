package br.com.plataformaavaliacoes.aluno;

import java.util.List;

/** Resultado da adição em lote: o que entrou, o que já existia (RN-24) e o que era inválido. */
public record ResultadoImportacao(List<String> adicionados, List<String> jaExistentes, List<String> invalidos) {
}
