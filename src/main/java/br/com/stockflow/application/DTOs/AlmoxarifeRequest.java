package br.com.stockflow.application.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AlmoxarifeRequest(
        @NotBlank String nome,
        @NotBlank String cpf,
        @Email @NotBlank String email,
        String telefone,
        @Schema(description = "Obrigatória no cadastro; na edição, deixe vazia para manter a atual.")
        String senha,
        @Schema(description = "ROLE_ADMIN ou ROLE_USER. Se omitido no cadastro, assume ROLE_USER.")
        @Pattern(regexp = "ROLE_ADMIN|ROLE_USER") String role
) {
}
