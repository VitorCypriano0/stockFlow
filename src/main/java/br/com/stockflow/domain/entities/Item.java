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
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "itens", uniqueConstraints = {
        @UniqueConstraint(name = "uk_itens_empresa_codigo", columnNames = {"empresa_id", "codigo"})
})
@Getter
@Setter
@NoArgsConstructor
public class Item {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String codigo;

    @Column(nullable = false)
    private String nome;

    @Column(length = 1000)
    private String descricao;

    @Column(nullable = false)
    private String unidade = "UN";

    @Column(nullable = false)
    private int quantidadeEstoque;

    @Column(nullable = false)
    private int estoqueMinimo;

    @Column(length = 8)
    private String ncmCodigo;

    @Column(length = 1000)
    private String ncmDescricao;

    @jakarta.persistence.Version
    private Long versao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "fornecedor_id", nullable = false)
    private Fornecedor fornecedor;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Column(nullable = false)
    private boolean ativo = true;

    public void darEntrada(int quantidade) {
        exigirQuantidadePositiva(quantidade);
        quantidadeEstoque += quantidade;
    }

    public void darSaida(int quantidade) {
        exigirQuantidadePositiva(quantidade);
        if (quantidade > quantidadeEstoque) {
            throw new IllegalArgumentException("Estoque insuficiente para registrar esta saída.");
        }
        quantidadeEstoque -= quantidade;
    }

    public boolean abaixoDoMinimo() {
        return quantidadeEstoque < estoqueMinimo;
    }

    private void exigirQuantidadePositiva(int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade deve ser maior que zero.");
        }
    }

    public Item(
            String codigo,
            String nome,
            String descricao,
            String unidade,
            int estoqueMinimo,
            Fornecedor fornecedor,
            Empresa empresa
    ) {
        setEmpresa(empresa);
        setCodigo(codigo);
        setNome(nome);
        setDescricao(descricao);
        setUnidade(unidade);
        setEstoqueMinimo(estoqueMinimo);
        setFornecedor(fornecedor);
    }

    public void setCodigo(String codigo) {
        if (codigo == null || codigo.isBlank()) {
            throw new IllegalArgumentException("O código do item é obrigatório.");
        }
        this.codigo = codigo.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public void setNome(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new IllegalArgumentException("O nome do item é obrigatório.");
        }
        this.nome = nome.trim();
    }

    public void setUnidade(String unidade) {
        if (unidade == null || unidade.isBlank()) {
            throw new IllegalArgumentException("A unidade do item é obrigatória.");
        }
        this.unidade = unidade.trim().toUpperCase(java.util.Locale.ROOT);
    }

    public void setEstoqueMinimo(int estoqueMinimo) {
        if (estoqueMinimo < 0) {
            throw new IllegalArgumentException("O estoque mínimo não pode ser negativo.");
        }
        this.estoqueMinimo = estoqueMinimo;
    }

    public void setQuantidadeEstoque(int quantidadeEstoque) {
        if (quantidadeEstoque < 0) {
            throw new IllegalArgumentException("A quantidade em estoque não pode ser negativa.");
        }
        this.quantidadeEstoque = quantidadeEstoque;
    }

    public void setFornecedor(Fornecedor fornecedor) {
        if (fornecedor == null) {
            throw new IllegalArgumentException("O item deve estar associado a um fornecedor.");
        }
        if (!fornecedor.isAtivo()) {
            throw new IllegalArgumentException("Selecione um fornecedor ativo.");
        }
        if (empresa != null && !mesmaEmpresa(empresa, fornecedor.getEmpresa())) {
            throw new IllegalArgumentException("O fornecedor deve pertencer à mesma empresa do item.");
        }
        this.fornecedor = fornecedor;
    }

    public void setEmpresa(Empresa empresa) {
        if (empresa == null) {
            throw new IllegalArgumentException("O item deve estar associado a uma empresa.");
        }
        if (fornecedor != null && !mesmaEmpresa(empresa, fornecedor.getEmpresa())) {
            throw new IllegalArgumentException("O fornecedor deve pertencer à mesma empresa do item.");
        }
        this.empresa = empresa;
    }

    public void exigirAtivo() {
        if (!ativo) {
            throw new IllegalArgumentException("Selecione um item ativo.");
        }
    }

    public void atualizarCadastro(
            String codigo,
            String nome,
            String descricao,
            String unidade,
            int estoqueMinimo,
            Fornecedor fornecedor
    ) {
        setCodigo(codigo);
        setNome(nome);
        setDescricao(descricao);
        setUnidade(unidade);
        setEstoqueMinimo(estoqueMinimo);
        setFornecedor(fornecedor);
    }

    private boolean mesmaEmpresa(Empresa primeira, Empresa segunda) {
        if (primeira == null || segunda == null) {
            return false;
        }
        if (primeira.getId() == null || segunda.getId() == null) {
            return primeira == segunda;
        }
        return primeira.getId().equals(segunda.getId());
    }
}
