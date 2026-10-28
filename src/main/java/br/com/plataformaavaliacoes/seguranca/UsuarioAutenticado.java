package br.com.plataformaavaliacoes.seguranca;

import java.io.Serial;
import java.io.Serializable;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.security.core.CredentialsContainer;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import br.com.plataformaavaliacoes.usuario.Perfil;
import br.com.plataformaavaliacoes.usuario.Usuario;

/** Usuário guardado na sessão. Imutável, exceto pela remoção do hash após a autenticação. */
public final class UsuarioAutenticado implements UserDetails, CredentialsContainer, Serializable {

    @Serial
    private static final long serialVersionUID = 1L;

    private final UUID id;
    private final String login;
    private final String nome;
    private final Perfil perfil;
    private final boolean ativo;
    private final boolean bloqueado;
    private final boolean trocaSenhaObrigatoria;
    private String senhaHash;

    private UsuarioAutenticado(UUID id, String login, String nome, Perfil perfil, String senhaHash,
            boolean ativo, boolean bloqueado, boolean trocaSenhaObrigatoria) {
        this.id = id;
        this.login = login;
        this.nome = nome;
        this.perfil = perfil;
        this.senhaHash = senhaHash;
        this.ativo = ativo;
        this.bloqueado = bloqueado;
        this.trocaSenhaObrigatoria = trocaSenhaObrigatoria;
    }

    public static UsuarioAutenticado de(Usuario usuario, Instant agora) {
        return new UsuarioAutenticado(
                usuario.getId(),
                LoginDeUsuario.de(usuario),
                usuario.getNome(),
                usuario.getPerfil(),
                usuario.getSenhaHash(),
                usuario.isAtivo(),
                usuario.estaBloqueadoEm(agora),
                usuario.isTrocaSenhaObrigatoria());
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(perfil.authority()));
    }

    @Override
    public String getPassword() {
        return senhaHash;
    }

    @Override
    public String getUsername() {
        return login;
    }

    @Override
    public boolean isAccountNonLocked() {
        return !bloqueado;
    }

    @Override
    public boolean isEnabled() {
        return ativo;
    }

    @Override
    public void eraseCredentials() {
        this.senhaHash = null;
    }

    public UUID getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public Perfil getPerfil() {
        return perfil;
    }

    public boolean isProfessor() {
        return perfil == Perfil.PROFESSOR;
    }

    public boolean isTrocaSenhaObrigatoria() {
        return trocaSenhaObrigatoria;
    }
}
