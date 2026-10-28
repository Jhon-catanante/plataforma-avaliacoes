package br.com.plataformaavaliacoes.compartilhado;

import java.time.Clock;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import br.com.plataformaavaliacoes.turma.TurmaService;
import br.com.plataformaavaliacoes.usuario.Perfil;
import br.com.plataformaavaliacoes.usuario.Usuario;
import br.com.plataformaavaliacoes.usuario.UsuarioRepository;

/** Garante a turma única e o professor inicial. Idempotente: rodar várias vezes não duplica nada. */
@Component
class InicializacaoDeDados implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(InicializacaoDeDados.class);
    private static final int TAMANHO_MINIMO_SENHA = 8;

    private final TurmaService turmaService;
    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final ProfessorInicialProperties professorInicial;
    private final String nomeInicialDaTurma;
    private final Clock clock;

    InicializacaoDeDados(TurmaService turmaService, UsuarioRepository usuarioRepository,
            PasswordEncoder passwordEncoder, ProfessorInicialProperties professorInicial,
            @Value("${app.turma.nome-inicial}") String nomeInicialDaTurma, Clock clock) {
        this.turmaService = turmaService;
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
        this.professorInicial = professorInicial;
        this.nomeInicialDaTurma = nomeInicialDaTurma;
        this.clock = clock;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        turmaService.garantirTurmaCriada(nomeInicialDaTurma);
        criarProfessorInicialSeNecessario();
    }

    private void criarProfessorInicialSeNecessario() {
        if (usuarioRepository.existsByPerfil(Perfil.PROFESSOR)) {
            return;
        }
        if (!professorInicial.configurado()) {
            log.warn("Nenhum professor cadastrado. Defina PROFESSOR_INICIAL_EMAIL e PROFESSOR_INICIAL_SENHA.");
            return;
        }
        if (professorInicial.senha().length() < TAMANHO_MINIMO_SENHA) {
            throw new IllegalStateException(
                    "PROFESSOR_INICIAL_SENHA deve ter pelo menos " + TAMANHO_MINIMO_SENHA + " caracteres");
        }
        usuarioRepository.save(Usuario.novoProfessor(professorInicial.nome(), professorInicial.email(),
                passwordEncoder.encode(professorInicial.senha()), clock.instant()));
        log.info("Professor inicial criado: {} (troca de senha obrigatória no primeiro acesso)",
                professorInicial.email());
    }
}
