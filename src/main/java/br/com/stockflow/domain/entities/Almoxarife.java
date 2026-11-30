package br.com.stockflow.domain.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.AllArgsConstructor;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;
import lombok.Setter;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

@Entity
@Table(name = "almoxarifes")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Almoxarife implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Column(nullable = false, unique = true)
    private String cpf;

    @Column(nullable = false, unique = true)
    private String email;

    // A senha nunca é armazenada em texto puro; o campo guarda somente o hash BCrypt.
    // Pode ficar vazio em registros antigos até o primeiro cadastro/autenticação.
    @Column(name = "senha_hash")
    private String senhaHash;

    private String telefone;

    @Column(nullable = false)
    private boolean ativo = true;

    @Column(nullable = false, columnDefinition = "boolean default false")
    private boolean bloqueado;

    @Column(nullable = false, length = 32, columnDefinition = "varchar(32) default 'ROLE_USER'")
    private String role = "ROLE_USER";

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
    private Empresa empresa;

    @Transient
    public Perfil getPerfil() {
        return "ROLE_ADMIN".equals(role) ? Perfil.ADMIN : Perfil.ALMOXARIFE;
    }

    @Transient
    public void setPerfil(Perfil perfil) {
        this.role = perfil == Perfil.ADMIN ? "ROLE_ADMIN" : "ROLE_USER";
    }

    public boolean podeAcessar() {
        return ativo && !bloqueado;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(this.role));
    }

    @Override
    public String getPassword() {
        return this.senhaHash;
    }

    @Override
    public String getUsername() {
        return this.email;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return this.ativo && !this.bloqueado;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return this.ativo;
    }
}
