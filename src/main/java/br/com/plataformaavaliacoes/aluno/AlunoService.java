package br.com.plataformaavaliacoes.aluno;

import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import br.com.plataformaavaliacoes.usuario.Perfil;
import br.com.plataformaavaliacoes.usuario.Usuario;
import br.com.plataformaavaliacoes.usuario.UsuarioRepository;

/** Gestão de alunos pelo professor (RF-02, RF-04). */
@Service
public class AlunoService {

    static final int TAMANHO_MAXIMO_NOME = 120;
    static final int MAXIMO_NOMES_POR_LOTE = 200;

    private final UsuarioRepository usuarioRepository;
    private final Clock clock;

    AlunoService(UsuarioRepository usuarioRepository, Clock clock) {
        this.usuarioRepository = usuarioRepository;
        this.clock = clock;
    }

    @Transactional(readOnly = true)
    public List<AlunoResumo> listar() {
        Instant agora = clock.instant();
        return usuarioRepository.findAllByPerfilOrderByNomeAsc(Perfil.ALUNO).stream()
                .map(aluno -> AlunoResumo.de(aluno, agora))
                .toList();
    }

    /** Lista exibida na tela de entrada do aluno (somente ativos). */
    @Transactional(readOnly = true)
    public List<AlunoParaAcesso> listarParaAcesso() {
        return usuarioRepository.findAllByPerfilAndAtivoTrueOrderByNomeAsc(Perfil.ALUNO).stream()
                .map(AlunoParaAcesso::de)
                .toList();
    }

    /** Aluno ativo para o fluxo de entrada; vazio se não existe ou está desativado. */
    @Transactional(readOnly = true)
    public Optional<AlunoParaAcesso> buscarParaAcesso(UUID id) {
        return usuarioRepository.findByIdAndPerfil(id, Perfil.ALUNO)
                .filter(Usuario::isAtivo)
                .map(AlunoParaAcesso::de);
    }

    @Transactional(readOnly = true)
    public AlunoResumo buscarResumo(UUID id) {
        return AlunoResumo.de(buscar(id), clock.instant());
    }

    private Usuario buscar(UUID id) {
        return usuarioRepository.findByIdAndPerfil(id, Perfil.ALUNO).orElseThrow(AlunoNaoEncontradoException::new);
    }

    /** Uma linha por aluno. Linhas vazias são ignoradas; nomes repetidos (RN-24) são informados. */
    @Transactional
    public ResultadoImportacao adicionarEmLote(String listaDeNomes) {
        List<String> adicionados = new ArrayList<>();
        List<String> jaExistentes = new ArrayList<>();
        List<String> invalidos = new ArrayList<>();
        Set<String> vistosNoLote = new HashSet<>();

        List<String> linhas = (listaDeNomes == null ? "" : listaDeNomes).lines()
                .map(String::strip)
                .filter(linha -> !linha.isEmpty())
                .toList();
        if (linhas.size() > MAXIMO_NOMES_POR_LOTE) {
            throw new IllegalArgumentException("Envie no máximo " + MAXIMO_NOMES_POR_LOTE + " nomes por vez.");
        }

        for (String linha : linhas) {
            String nome = Usuario.normalizarNome(linha);
            if (nome.length() > TAMANHO_MAXIMO_NOME) {
                invalidos.add(nome);
            } else if (!vistosNoLote.add(nome.toLowerCase(Locale.ROOT))
                    || usuarioRepository.existsByPerfilAndNomeIgnoreCase(Perfil.ALUNO, nome)) {
                jaExistentes.add(nome);
            } else {
                usuarioRepository.save(Usuario.novoAluno(nome));
                adicionados.add(nome);
            }
        }
        return new ResultadoImportacao(adicionados, jaExistentes, invalidos);
    }

    @Transactional
    public void renomear(UUID id, String novoNome) {
        String nome = Usuario.normalizarNome(novoNome);
        if (usuarioRepository.existsByPerfilAndNomeIgnoreCaseAndIdNot(Perfil.ALUNO, nome, id)) {
            throw new NomeDeAlunoDuplicadoException(nome);
        }
        buscar(id).renomear(nome);
    }

    @Transactional
    public void desativar(UUID id) {
        buscar(id).desativar();
    }

    @Transactional
    public void reativar(UUID id) {
        buscar(id).reativar();
    }

    /** RF-04: a conta volta a "sem senha" e o aluno cria uma nova no próximo acesso. */
    @Transactional
    public void resetarSenha(UUID id) {
        buscar(id).resetarSenha();
    }

    @Transactional(readOnly = true)
    public long contarAtivos() {
        return usuarioRepository.countByPerfilAndAtivoTrue(Perfil.ALUNO);
    }

    @Transactional(readOnly = true)
    public long contarAtivosComContaAtivada() {
        return usuarioRepository.countByPerfilAndAtivoTrueAndSenhaHashIsNotNull(Perfil.ALUNO);
    }
}
