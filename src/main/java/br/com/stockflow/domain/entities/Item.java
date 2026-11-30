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

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "empresa_id")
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
}
