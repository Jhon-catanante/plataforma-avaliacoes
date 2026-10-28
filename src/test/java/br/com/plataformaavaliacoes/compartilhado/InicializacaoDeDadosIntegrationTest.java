package br.com.plataformaavaliacoes.compartilhado;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;

import br.com.plataformaavaliacoes.DadosDeTeste;
import br.com.plataformaavaliacoes.TesteDeIntegracao;
import br.com.plataformaavaliacoes.turma.TurmaService;
import br.com.plataformaavaliacoes.usuario.Perfil;
import br.com.plataformaavaliacoes.usuario.Usuario;
import br.com.plataformaavaliacoes.usuario.UsuarioRepository;

@TesteDeIntegracao
class InicializacaoDeDadosIntegrationTest {

    @Autowired
    private InicializacaoDeDados inicializacao;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private TurmaService turmaService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    void criaProfessorInicialComTrocaDeSenhaObrigatoria() {
        Usuario professor = usuarioRepository
                .findByPerfilAndEmailIgnoreCase(Perfil.PROFESSOR, DadosDeTeste.EMAIL_PROFESSOR_INICIAL)
                .orElseThrow();

        assertThat(professor.isTrocaSenhaObrigatoria()).isTrue();
        assertThat(passwordEncoder.matches("senha-inicial-123", professor.getSenhaHash())).isTrue();
        assertThat(professor.getSenhaHash()).startsWith("{bcrypt}");
    }

    @Test
    void criaTurmaComCodigoDeAcesso() {
        assertThat(turmaService.obter().getCodigoAcesso()).matches("[A-HJ-NP-Z2-9]{6}");
    }

    @Test
    void executarNovamenteNaoDuplicaNada() {
        long professoresAntes = usuarioRepository.findAll().stream().filter(u -> !u.isAluno()).count();
        String codigoAntes = turmaService.obter().getCodigoAcesso();

        inicializacao.run(null);

        assertThat(usuarioRepository.findAll().stream().filter(u -> !u.isAluno()).count()).isEqualTo(professoresAntes);
        assertThat(turmaService.obter().getCodigoAcesso()).isEqualTo(codigoAntes);
    }
}
