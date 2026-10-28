package br.com.plataformaavaliacoes.turma;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TurmaService {

    private final TurmaRepository turmaRepository;
    private final GeradorDeCodigoDeAcesso geradorDeCodigo;

    TurmaService(TurmaRepository turmaRepository, GeradorDeCodigoDeAcesso geradorDeCodigo) {
        this.turmaRepository = turmaRepository;
        this.geradorDeCodigo = geradorDeCodigo;
    }

    /** Cria a turma única na primeira inicialização. Idempotente. */
    @Transactional
    public void garantirTurmaCriada(String nomeInicial) {
        if (!turmaRepository.existsById(Turma.ID_UNICO)) {
            turmaRepository.save(new Turma(nomeInicial, geradorDeCodigo.gerar()));
        }
    }

    @Transactional(readOnly = true)
    public Turma obter() {
        return turmaRepository.findById(Turma.ID_UNICO)
                .orElseThrow(() -> new IllegalStateException("Turma não inicializada"));
    }

    @Transactional
    public void renomear(String novoNome) {
        obter().renomear(novoNome);
    }

    /** RN-28: o código anterior deixa de valer imediatamente. */
    @Transactional
    public String gerarNovoCodigo() {
        Turma turma = obter();
        turma.trocarCodigoAcesso(geradorDeCodigo.gerar());
        return turma.getCodigoAcesso();
    }

    /** Comparação em tempo constante, ignorando espaços e maiúsculas/minúsculas digitados pelo aluno. */
    @Transactional(readOnly = true)
    public boolean codigoConfere(String codigoInformado) {
        if (codigoInformado == null || codigoInformado.isBlank()) {
            return false;
        }
        String normalizado = codigoInformado.strip().toUpperCase(Locale.ROOT);
        return MessageDigest.isEqual(
                normalizado.getBytes(StandardCharsets.UTF_8),
                obter().getCodigoAcesso().getBytes(StandardCharsets.UTF_8));
    }
}
