package br.com.plataformaavaliacoes.turma;

import java.time.Instant;
import java.util.Objects;

import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** Turma única atendida pelo sistema (ADR 9). Sempre existe exatamente uma linha, com {@code id = 1}. */
@Entity
@Table(name = "turma")
public class Turma {

    static final short ID_UNICO = 1;

    @Id
    private Short id;

    @Column(nullable = false, length = 80)
    private String nome;

    @Column(name = "codigo_acesso", nullable = false, length = 12)
    private String codigoAcesso;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    protected Turma() {
        // JPA
    }

    Turma(String nome, String codigoAcesso) {
        this.id = ID_UNICO;
        this.nome = Objects.requireNonNull(nome).strip();
        this.codigoAcesso = Objects.requireNonNull(codigoAcesso);
    }

    void renomear(String novoNome) {
        this.nome = Objects.requireNonNull(novoNome).strip();
    }

    void trocarCodigoAcesso(String novoCodigo) {
        this.codigoAcesso = Objects.requireNonNull(novoCodigo);
    }

    public String getNome() {
        return nome;
    }

    public String getCodigoAcesso() {
        return codigoAcesso;
    }
}
