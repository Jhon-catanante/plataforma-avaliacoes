package br.com.plataformaavaliacoes.usuario;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UsuarioRepository extends JpaRepository<Usuario, UUID> {

    Optional<Usuario> findByPerfilAndEmailIgnoreCase(Perfil perfil, String email);

    Optional<Usuario> findByIdAndPerfil(UUID id, Perfil perfil);

    List<Usuario> findAllByPerfilOrderByNomeAsc(Perfil perfil);

    List<Usuario> findAllByPerfilAndAtivoTrueOrderByNomeAsc(Perfil perfil);

    boolean existsByPerfil(Perfil perfil);

    boolean existsByPerfilAndNomeIgnoreCase(Perfil perfil, String nome);

    boolean existsByPerfilAndNomeIgnoreCaseAndIdNot(Perfil perfil, String nome, UUID id);

    long countByPerfilAndAtivoTrue(Perfil perfil);

    long countByPerfilAndAtivoTrueAndSenhaHashIsNotNull(Perfil perfil);

    /**
     * RN-25: define a senha somente se a conta continua sem senha. Atômico — em duas tentativas
     * simultâneas de primeiro acesso, apenas uma atualiza a linha.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("""
            update Usuario u
               set u.senhaHash = :senhaHash, u.senhaDefinidaEm = :agora, u.atualizadoEm = :agora
             where u.id = :id and u.perfil = br.com.plataformaavaliacoes.usuario.Perfil.ALUNO
               and u.ativo = true and u.senhaHash is null
            """)
    int definirSenhaDoPrimeiroAcesso(@Param("id") UUID id, @Param("senhaHash") String senhaHash,
            @Param("agora") Instant agora);

    // Atualizações atômicas do controle de tentativas (RN-27): evitam conflito de versão
    // quando várias tentativas de login chegam ao mesmo tempo.

    @Modifying(clearAutomatically = true)
    @Query("update Usuario u set u.tentativasFalhas = u.tentativasFalhas + 1 where u.id = :id")
    int incrementarTentativasFalhas(@Param("id") UUID id);

    @Modifying(clearAutomatically = true)
    @Query("""
            update Usuario u set u.bloqueadoAte = :ate, u.tentativasFalhas = 0
             where u.id = :id and u.tentativasFalhas >= :limite
            """)
    int bloquearSeAtingiuLimite(@Param("id") UUID id, @Param("limite") short limite, @Param("ate") Instant ate);

    @Modifying(clearAutomatically = true)
    @Query("""
            update Usuario u set u.tentativasFalhas = 0, u.bloqueadoAte = null
             where u.id = :id and (u.tentativasFalhas > 0 or u.bloqueadoAte is not null)
            """)
    int zerarTentativasFalhas(@Param("id") UUID id);
}
