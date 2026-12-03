package br.com.stockflow.domain.entities;

import jakarta.persistence.Column;
import jakarta.persistence.AttributeOverride;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import br.com.stockflow.domain.valueobject.CPF;
import lombok.Getter;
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
@EqualsAndHashCode(onlyExplicitlyIncluded = true)
public class Almoxarife implements UserDetails {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @EqualsAndHashCode.Include
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Embedded
    @AttributeOverride(name = "cpf", column = @Column(name = "cpf", nullable = false, unique = true))
    private CPF cpf;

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

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    public Almoxarife(
            String nome,
            CPF cpf,
            String email,
            String telefone,
            String senhaHash,
            String role,
            Empresa empresa
    ) {
        setNome(nome);
        setCpf(cpf);
        setEmail(email);
        setTelefone(telefone);
        setSenhaHash(senhaHash);
        setRole(role);
        setEmpresa(empresa);
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome do almoxarife é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public void setCpf(CPF cpf) {
        if (cpf == null) {
            throw new IllegalArgumentException("O CPF do almoxarife é obrigatório.");
        }
        this.cpf = cpf;
    }

    public void setEmail(String email) {
        if (email == null || email.isBlank() || !email.contains("@")) {
            throw new IllegalArgumentException("Informe um e-mail válido para o almoxarife.");
        }
        this.email = email.trim().toLowerCase(java.util.Locale.ROOT);
    }

    public void setRole(String role) {
        if (!"ROLE_ADMIN".equals(role) && !"ROLE_USER".equals(role)) {
            throw new IllegalArgumentException("O perfil deve ser ROLE_ADMIN ou ROLE_USER.");
        }
        this.role = role;
    }

    public void setEmpresa(Empresa empresa) {
        if (empresa == null) {
            throw new IllegalArgumentException("O almoxarife deve estar associado a uma empresa.");
        }
        this.empresa = empresa;
    }

    public void alterarRole(String role, boolean propriaConta) {
        if (propriaConta && !this.role.equals(role)) {
            throw new IllegalArgumentException("Você não pode alterar o seu próprio perfil.");
        }
        setRole(role);
    }

    public void desativar(boolean propriaConta) {
        if (propriaConta) {
            throw new IllegalArgumentException("Você não pode desativar a sua própria conta.");
        }
        this.ativo = false;
    }

    public void alterarBloqueio(boolean bloqueado, boolean propriaConta) {
        if (propriaConta) {
            throw new IllegalArgumentException("Você não pode bloquear a sua própria conta.");
        }
        if (!ativo) {
            throw new IllegalArgumentException("Não é possível alterar o acesso de um almoxarife inativo.");
        }
        this.bloqueado = bloqueado;
    }

    public void atualizarCadastro(String nome, CPF cpf, String email, String telefone) {
        setNome(nome);
        setCpf(cpf);
        setEmail(email);
        setTelefone(telefone);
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
