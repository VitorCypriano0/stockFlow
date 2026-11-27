package br.com.stockflow.application.dto;

/** Situação da instalação, consultada pelo aplicativo desktop. */
public record StatusInstalacaoResponse(
        boolean possuiAdministrador,
        long totalEmpresas,
        boolean chaveConfigurada
) {
}
