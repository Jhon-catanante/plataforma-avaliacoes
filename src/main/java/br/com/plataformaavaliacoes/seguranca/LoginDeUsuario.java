package br.com.plataformaavaliacoes.seguranca;

import java.util.Optional;
import java.util.UUID;
import java.util.regex.Pattern;

import br.com.plataformaavaliacoes.usuario.Usuario;

/**
 * Identificador usado no formulário de login: o professor informa o e-mail; o aluno escolhe o próprio nome
 * na lista e o formulário envia o id da conta. Os formatos não se confundem (e-mail sempre contém "@").
 */
final class LoginDeUsuario {

    private static final Pattern FORMATO_UUID =
            Pattern.compile("^[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}$");

    private LoginDeUsuario() {
    }

    static String de(Usuario usuario) {
        return usuario.isAluno() ? usuario.getId().toString() : usuario.getEmail();
    }

    static Optional<UUID> comoIdDeAluno(String login) {
        if (login == null || !FORMATO_UUID.matcher(login).matches()) {
            return Optional.empty();
        }
        return Optional.of(UUID.fromString(login));
    }
}
