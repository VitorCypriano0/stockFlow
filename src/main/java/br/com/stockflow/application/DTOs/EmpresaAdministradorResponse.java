package br.com.stockflow.application.DTOs;

public record EmpresaAdministradorResponse(
        Long empresaId,
        String empresaNome,
        Long administradorId,
        String administradorNome,
        String administradorEmail
) {
}
