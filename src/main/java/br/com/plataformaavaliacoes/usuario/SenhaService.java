package br.com.plataformaavaliacoes.usuario;

import java.time.Clock;
import java.util.Optional;
import java.util.UUID;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SenhaService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final Clock clock;

    SenhaService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.clock = clock;
    }

    /**
     * RN-25: define a senha do aluno no primeiro acesso.
     *
     * @return o aluno com a senha definida, ou vazio se a conta não existe, está inativa ou já tem senha
     */
    @Transactional
    public Optional<Usuario> definirNoPrimeiroAcesso(UUID alunoId, String senha) {
        int atualizados = usuarioRepository.definirSenhaDoPrimeiroAcesso(
                alunoId, passwordEncoder.encode(senha), clock.instant());
        return atualizados == 1 ? usuarioRepository.findById(alunoId) : Optional.empty();
    }

    @Transactional
    public Usuario trocar(UUID usuarioId, String senhaAtual, String novaSenha) {
        Usuario usuario = usuarioRepository.findById(usuarioId)
                .orElseThrow(() -> new IllegalStateException("Usuário autenticado não encontrado"));
        if (!usuario.possuiSenha() || !passwordEncoder.matches(senhaAtual, usuario.getSenhaHash())) {
            throw new TrocaDeSenhaRecusadaException("A senha atual está incorreta.");
        }
        if (passwordEncoder.matches(novaSenha, usuario.getSenhaHash())) {
            throw new TrocaDeSenhaRecusadaException("A nova senha deve ser diferente da atual.");
        }
        usuario.definirSenha(passwordEncoder.encode(novaSenha), clock.instant());
        return usuario;
    }
}
