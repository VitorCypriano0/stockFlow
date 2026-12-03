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
import java.time.LocalDateTime;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "historico_movimentacoes")
@Getter
@Setter
@NoArgsConstructor
public class MovimentacaoHistorico {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long movimentacaoId;

    @Column(nullable = false)
    private String acao;

    @Column(nullable = false)
    private String tipo;

    @Column(nullable = false)
    private String itemNome;

    @Column(nullable = false)
    private int quantidade;

    @Column(nullable = false)
    private Long almoxarifeId;

    @Column(nullable = false)
    private String almoxarifeNome;

    @Column(nullable = false)
    private LocalDateTime dataHora;

    @Column(length = 1000)
    private String observacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "empresa_id", nullable = false)
    private Empresa empresa;

    public MovimentacaoHistorico(Movimentacao movimentacao, String acao, Almoxarife responsavel) {
        if (movimentacao == null || responsavel == null || acao == null || acao.isBlank()) {
            throw new IllegalArgumentException("A auditoria precisa de movimentação, ação e responsável.");
        }
        if (movimentacao.getEmpresa() == null || responsavel.getEmpresa() == null
                || !movimentacao.getEmpresa().getId().equals(responsavel.getEmpresa().getId())) {
            throw new IllegalArgumentException("O responsável e a movimentação devem pertencer à mesma empresa.");
        }
        this.movimentacaoId = movimentacao.getId();
        this.acao = acao;
        this.tipo = movimentacao.getTipo().name();
        this.itemNome = movimentacao.getItem().getNome();
        this.quantidade = movimentacao.getQuantidade();
        this.almoxarifeId = responsavel.getId();
        this.almoxarifeNome = responsavel.getNome();
        this.empresa = movimentacao.getEmpresa();
        this.dataHora = LocalDateTime.now();
        this.observacao = movimentacao.getObservacao();
    }
}
