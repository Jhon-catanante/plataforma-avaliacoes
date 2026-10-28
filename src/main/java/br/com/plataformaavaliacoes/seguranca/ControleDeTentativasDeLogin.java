package br.com.plataformaavaliacoes.seguranca;

import java.time.Clock;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.event.AuthenticationFailureBadCredentialsEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.plataformaavaliacoes.usuario.Usuario;
import br.com.plataformaavaliacoes.usuario.UsuarioRepository;

/**
 * RN-27: 5 falhas de senha consecutivas bloqueiam a conta por 15 minutos. Conta bloqueada é recusada
 * antes da verificação da senha (LockedException), então tentativas durante o bloqueio não contam.
 */
@Component
class ControleDeTentativasDeLogin {

    private final UsuarioDetailsService usuarioDetailsService;
    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    ControleDeTentativasDeLogin(UsuarioDetailsService usuarioDetailsService, UsuarioRepository usuarioRepository,
            Clock clock) {
        this.usuarioDetailsService = usuarioDetailsService;
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @EventListener
    @Transactional
    void aoFalharPorSenhaIncorreta(AuthenticationFailureBadCredentialsEvent evento) {
        usuarioDetailsService.buscarPorLogin(evento.getAuthentication().getName()).ifPresent(usuario -> {
            usuarioRepository.incrementarTentativasFalhas(usuario.getId());
            usuarioRepository.bloquearSeAtingiuLimite(usuario.getId(), (short) Usuario.LIMITE_TENTATIVAS_FALHAS,
                    clock.instant().plus(Usuario.DURACAO_BLOQUEIO));
        });
    }

    @EventListener
    @Transactional
    void aoAutenticar(AuthenticationSuccessEvent evento) {
        if (evento.getAuthentication().getPrincipal() instanceof UsuarioAutenticado usuario) {
            usuarioRepository.zerarTentativasFalhas(usuario.getId());
        }
    }
}
