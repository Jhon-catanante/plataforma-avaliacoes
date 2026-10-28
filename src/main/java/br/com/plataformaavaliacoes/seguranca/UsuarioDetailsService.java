package br.com.plataformaavaliacoes.seguranca;

import java.time.Clock;
import java.util.Optional;

import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.plataformaavaliacoes.usuario.Perfil;
import br.com.plataformaavaliacoes.usuario.Usuario;
import br.com.plataformaavaliacoes.usuario.UsuarioRepository;

@Service
class UsuarioDetailsService implements UserDetailsService {

    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    UsuarioDetailsService(UsuarioRepository usuarioRepository, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    /** Conta sem senha (aluno que ainda não fez o primeiro acesso) não autentica por senha. */
    @Override
    @Transactional(readOnly = true)
    public UsuarioAutenticado loadUserByUsername(String login) {
        return buscarPorLogin(login)
                .filter(Usuario::possuiSenha)
                .map(usuario -> UsuarioAutenticado.de(usuario, clock.instant()))
                .orElseThrow(() -> new UsernameNotFoundException("Usuário não encontrado"));
    }

    Optional<Usuario> buscarPorLogin(String login) {
        if (login == null || login.isBlank()) {
            return Optional.empty();
        }
        return LoginDeUsuario.comoIdDeAluno(login)
                .map(id -> usuarioRepository.findByIdAndPerfil(id, Perfil.ALUNO))
                .orElseGet(() -> usuarioRepository.findByPerfilAndEmailIgnoreCase(Perfil.PROFESSOR, login.strip()));
    }
}
