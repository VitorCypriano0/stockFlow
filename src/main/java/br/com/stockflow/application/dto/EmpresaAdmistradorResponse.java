package br.com.stockflow.application.dto;

public record EmpresaAdministradorResponse(
        Long empresaId,
        String empresaNome,
        Long administradorId,
        String administradorNome,
        String administradorEmail
) {
}
