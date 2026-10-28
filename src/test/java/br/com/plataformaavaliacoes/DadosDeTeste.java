package br.com.plataformaavaliacoes;

import java.time.Instant;
import java.util.UUID;

import org.springframework.boot.test.context.TestComponent;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.plataformaavaliacoes.seguranca.UsuarioAutenticado;
import br.com.plataformaavaliacoes.usuario.Usuario;
import br.com.plataformaavaliacoes.usuario.UsuarioRepository;

/** Monta cenários de teste. Cada teste começa com a base limpa, exceto o professor inicial e a turma. */
@TestComponent
public class DadosDeTeste {

    public static final String EMAIL_PROFESSOR_INICIAL = "professor.inicial@teste.local";
    public static final String SENHA = "senha-de-teste";

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final JdbcTemplate jdbcTemplate;

    DadosDeTeste(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder, JdbcTemplate jdbcTemplate) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.jdbcTemplate = jdbcTemplate;
    }

    public void limpar() {
        jdbcTemplate.update("DELETE FROM usuario WHERE perfil = 'ALUNO' OR lower(email) <> ?", EMAIL_PROFESSOR_INICIAL);
    }

    /** Aluno cadastrado pelo professor que ainda não fez o primeiro acesso. */
    public Usuario alunoSemSenha(String nome) {
        return usuarioRepository.save(Usuario.novoAluno(nome));
    }

    public Usuario alunoComSenha(String nome) {
        Usuario aluno = Usuario.novoAluno(nome);
        aluno.definirSenha(passwordEncoder.encode(SENHA), Instant.now());
        return usuarioRepository.save(aluno);
    }

    public Usuario professor(String email, boolean trocaDeSenhaObrigatoria) {
        Usuario professor = Usuario.novoProfessor("Professor de Teste", email, passwordEncoder.encode(SENHA),
                Instant.now());
        if (!trocaDeSenhaObrigatoria) {
            professor.definirSenha(passwordEncoder.encode(SENHA), Instant.now());
        }
        return usuarioRepository.save(professor);
    }

    public Usuario recarregar(UUID id) {
        return usuarioRepository.findById(id).orElseThrow();
    }

    public boolean senhaConfere(UUID id, String senha) {
        Usuario usuario = recarregar(id);
        return usuario.possuiSenha() && passwordEncoder.matches(senha, usuario.getSenhaHash());
    }

    /** Usuário já autenticado, para testar telas sem passar pelo formulário de login. */
    public UsuarioAutenticado autenticado(Usuario usuario) {
        return UsuarioAutenticado.de(usuario, Instant.now());
    }

    /** Simula o fim do bloqueio de 15 minutos (RN-27) sem esperar. */
    public void expirarBloqueio(UUID id) {
        jdbcTemplate.update("UPDATE usuario SET bloqueado_ate = now() - interval '1 minute' WHERE id = ?", id);
    }
}
