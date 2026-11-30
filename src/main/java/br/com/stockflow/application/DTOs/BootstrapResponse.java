package br.com.stockflow.application.DTOs;

public record BootstrapResponse(
        Long empresaId,
        String empresaNome,
        Long administradorId,
        String administradorNome,
        String administradorEmail
) {
}
