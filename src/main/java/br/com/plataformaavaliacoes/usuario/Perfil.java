package br.com.plataformaavaliacoes.usuario;

public enum Perfil {
    PROFESSOR,
    ALUNO;

    /** Nome da authority no Spring Security (ex.: {@code ROLE_PROFESSOR}). */
    public String authority() {
        return "ROLE_" + name();
    }
}
