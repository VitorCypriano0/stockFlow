package br.com.stockflow.application.DTOs;

public record ItemResponse(
        Long id,
        String codigo,
        String nome,
        String descricao,
        String unidade,
        String ncmCodigo,
        String ncmDescricao,
        int quantidadeEstoque,
        int estoqueMinimo,
        boolean estoqueBaixo,
        Long fornecedorId,
        String fornecedorNome,
        boolean ativo
) {
}
