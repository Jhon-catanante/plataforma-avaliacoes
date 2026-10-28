package br.com.plataformaavaliacoes.compartilhado;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Professor criado na primeira inicialização (variáveis PROFESSOR_INICIAL_*). */
@ConfigurationProperties("app.professor-inicial")
public record ProfessorInicialProperties(String nome, String email, String senha) {

    public boolean configurado() {
        return email != null && !email.isBlank() && senha != null && !senha.isBlank();
    }
}
