package br.com.stockflow.domain.entities;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "movimentacoes")
@Getter
@Setter
@NoArgsConstructor
public class Movimentacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "item_id", nullable = false)
    private Item item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "almoxarife_id", nullable = false)
    private Almoxarife almoxarife;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TipoMovimentacao tipo;

    @Column(nullable = false)
    private int quantidade;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Column(length = 1000)
    private String observacao;

    @Column(nullable = false)
    private boolean ativa = true;

    public void aplicarNoEstoque() {
        switch (tipo) {
            case ENTRADA -> item.darEntrada(quantidade);
            case SAIDA -> item.darSaida(quantidade);
        }
    }

    public void estornarDoEstoque() {
        switch (tipo) {
            case ENTRADA -> item.darSaida(quantidade);
            case SAIDA -> item.darEntrada(quantidade);
        }
    }

    public Movimentacao(
            Item item,
            Almoxarife almoxarife,
            Empresa empresa,
            TipoMovimentacao tipo,
            int quantidade,
            String observacao,
            LocalDateTime dataHora
    ) {
        setEmpresa(empresa);
        setItem(item);
        setAlmoxarife(almoxarife);
        setTipo(tipo);
        setQuantidade(quantidade);
        setObservacao(observacao);
        setDataHora(dataHora);
    }

    public void setEmpresa(Empresa empresa) {
        if (empresa == null) {
            throw new IllegalArgumentException("A movimentação deve estar associada a uma empresa.");
        }
        if (item != null && !mesmaEmpresa(empresa, item.getEmpresa())) {
            throw new IllegalArgumentException("O item deve pertencer à empresa da movimentação.");
        }
        if (almoxarife != null && !mesmaEmpresa(empresa, almoxarife.getEmpresa())) {
            throw new IllegalArgumentException("O almoxarife deve pertencer à empresa da movimentação.");
        }
        this.empresa = empresa;
    }

    public void setItem(Item item) {
        if (item == null) {
            throw new IllegalArgumentException("A movimentação deve estar associada a um item.");
        }
        item.exigirAtivo();
        if (empresa != null && !mesmaEmpresa(empresa, item.getEmpresa())) {
            throw new IllegalArgumentException("O item deve pertencer à empresa da movimentação.");
        }
        this.item = item;
    }

    public void setAlmoxarife(Almoxarife almoxarife) {
        if (almoxarife == null) {
            throw new IllegalArgumentException("A movimentação deve ter um almoxarife responsável.");
        }
        if (empresa != null && !mesmaEmpresa(empresa, almoxarife.getEmpresa())) {
            throw new IllegalArgumentException("O almoxarife deve pertencer à empresa da movimentação.");
        }
        this.almoxarife = almoxarife;
    }

    public void setTipo(TipoMovimentacao tipo) {
        if (tipo == null) {
            throw new IllegalArgumentException("O tipo da movimentação é obrigatório.");
        }
        this.tipo = tipo;
    }

    public void setQuantidade(int quantidade) {
        if (quantidade <= 0) {
            throw new IllegalArgumentException("A quantidade da movimentação deve ser maior que zero.");
        }
        this.quantidade = quantidade;
    }

    public void setDataHora(LocalDateTime dataHora) {
        if (dataHora == null) {
            throw new IllegalArgumentException("A data e hora da movimentação são obrigatórias.");
        }
        this.dataHora = dataHora;
    }

    public Item corrigir(Item item, TipoMovimentacao tipo, int quantidade, String observacao) {
        exigirAtiva();
        Item itemAnterior = this.item;
        estornarDoEstoque();
        setItem(item);
        setTipo(tipo);
        setQuantidade(quantidade);
        setObservacao(observacao);
        aplicarNoEstoque();
        return itemAnterior;
    }

    public void cancelar() {
        exigirAtiva();
        estornarDoEstoque();
        this.ativa = false;
    }

    private void exigirAtiva() {
        if (!ativa) {
            throw new IllegalArgumentException("Uma movimentação cancelada não pode ser alterada.");
        }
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
