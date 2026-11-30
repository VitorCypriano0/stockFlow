package br.com.stockflow.application.DTOs;

/** Situação da instalação, consultada pelo aplicativo desktop. */
public record StatusInstalacaoResponse(
        boolean possuiAdministrador,
        long totalEmpresas,
        boolean chaveConfigurada
) {
}
