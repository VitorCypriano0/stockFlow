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
import jakarta.persistence.UniqueConstraint;
import br.com.stockflow.domain.valueobject.CNPJ;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "fornecedores", uniqueConstraints = {
        @UniqueConstraint(name = "uk_fornecedores_empresa_cnpj", columnNames = {"empresa_id", "cnpj"})
})
@Getter
@Setter
@NoArgsConstructor
public class Fornecedor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String nome;

    @Embedded
    @AttributeOverride(name = "cnpj", column = @Column(name = "cnpj"))
    private CNPJ cnpj;

    private String contato;
    private String telefone;
    private String email;

    @Column(nullable = false)
    private boolean ativo = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    public Fornecedor(
            String nome,
            CNPJ cnpj,
            String contato,
            String telefone,
            String email,
            Empresa empresa
    ) {
        setNome(nome);
        setCnpj(cnpj);
        setContato(contato);
        setTelefone(telefone);
        setEmail(email);
        setEmpresa(empresa);
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome do fornecedor é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public void setEmpresa(Empresa empresa) {
        if (empresa == null) {
            throw new IllegalArgumentException("O fornecedor deve estar associado a uma empresa.");
        }
        this.empresa = empresa;
    }

    public void atualizarDados(String nome, CNPJ cnpj, String contato, String telefone, String email) {
        setNome(nome);
        setCnpj(cnpj);
        setContato(contato);
        setTelefone(telefone);
        setEmail(email);
    }
}
