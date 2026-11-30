package br.com.stockflow.application.DTOs;

public record FornecedorResponse(
        Long id,
        String nome,
        String cnpj,
        String contato,
        String telefone,
        String email,
        boolean ativo
) {
}
