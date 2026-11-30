package br.com.stockflow.application.DTOs;

public record AlmoxarifeResponse(
        Long id,
        String nome,
        String cpf,
        String email,
        String telefone,
        boolean ativo,
        boolean bloqueado,
        String role,
        Long empresaId,
        String empresaNome
) {
}
