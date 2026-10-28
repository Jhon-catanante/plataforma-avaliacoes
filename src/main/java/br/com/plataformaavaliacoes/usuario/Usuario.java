package br.com.plataformaavaliacoes.usuario;

import java.time.Duration;
import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

@Entity
@Table(name = "usuario")
public class Usuario {

    /** RN-27 */
    public static final int LIMITE_TENTATIVAS_FALHAS = 5;
    public static final Duration DURACAO_BLOQUEIO = Duration.ofMinutes(15);

    @Id
    private UUID id;

    @Column(nullable = false, length = 120)
    private String nome;

    @Column(length = 254)
    private String email;

    @Column(name = "senha_hash", length = 100)
    private String senhaHash;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private Perfil perfil;

    @Column(name = "troca_senha_obrigatoria", nullable = false)
    private boolean trocaSenhaObrigatoria;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(name = "tentativas_falhas", nullable = false)
    private short tentativasFalhas;

    @Column(name = "bloqueado_ate")
    private Instant bloqueadoAte;

    @Column(name = "senha_definida_em")
    private Instant senhaDefinidaEm;

    @CreationTimestamp
    @Column(name = "criado_em", nullable = false, updatable = false)
    private Instant criadoEm;

    @UpdateTimestamp
    @Column(name = "atualizado_em", nullable = false)
    private Instant atualizadoEm;

    @Version
    private Long versao;

    protected Usuario() {
        // JPA
    }

    private Usuario(String nome, Perfil perfil) {
        this.id = UUID.randomUUID();
        this.nome = normalizarNome(nome);
        this.perfil = perfil;
    }

    public static Usuario novoProfessor(String nome, String email, String senhaHash, Instant agora) {
        Usuario professor = new Usuario(nome, Perfil.PROFESSOR);
        professor.email = Objects.requireNonNull(email).trim().toLowerCase();
        professor.senhaHash = Objects.requireNonNull(senhaHash);
        professor.senhaDefinidaEm = agora;
        professor.trocaSenhaObrigatoria = true;
        return professor;
    }

    /** Aluno nasce sem senha: ele mesmo a cria no primeiro acesso (§2.1). */
    public static Usuario novoAluno(String nome) {
        return new Usuario(nome, Perfil.ALUNO);
    }

    /** Remove espaços nas pontas e espaços repetidos internos. */
    public static String normalizarNome(String nome) {
        return Objects.requireNonNull(nome).strip().replaceAll("\\s+", " ");
    }

    public void renomear(String novoNome) {
        this.nome = normalizarNome(novoNome);
    }

    public void definirSenha(String novoHash, Instant agora) {
        this.senhaHash = Objects.requireNonNull(novoHash);
        this.senhaDefinidaEm = agora;
        this.trocaSenhaObrigatoria = false;
        this.tentativasFalhas = 0;
        this.bloqueadoAte = null;
    }

    /** RF-04: a conta do aluno volta a "sem senha"; ele cria uma nova no próximo acesso. */
    public void resetarSenha() {
        if (perfil != Perfil.ALUNO) {
            throw new IllegalStateException("Somente a senha de alunos pode ser resetada");
        }
        this.senhaHash = null;
        this.senhaDefinidaEm = null;
        this.tentativasFalhas = 0;
        this.bloqueadoAte = null;
    }

    public void desativar() {
        this.ativo = false;
    }

    public void reativar() {
        this.ativo = true;
    }

    public boolean possuiSenha() {
        return senhaHash != null;
    }

    public boolean estaBloqueadoEm(Instant instante) {
        return bloqueadoAte != null && bloqueadoAte.isAfter(instante);
    }

    public boolean isAluno() {
        return perfil == Perfil.ALUNO;
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getEmail() {
        return email;
    }

    public String getSenhaHash() {
        return senhaHash;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public boolean isTrocaSenhaObrigatoria() {
        return trocaSenhaObrigatoria;
    }

    public boolean isAtivo() {
        return ativo;
    }

    public Instant getBloqueadoAte() {
        return bloqueadoAte;
    }

    public Instant getSenhaDefinidaEm() {
        return senhaDefinidaEm;
    }
}
