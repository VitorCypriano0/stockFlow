package br.com.stockflow.application.DTOs;

import br.com.stockflow.domain.entities.Perfil;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record AlmoxarifeRequest(
        @NotBlank String nome,
        @NotBlank String cpf,
        @Email @NotBlank String email,
        String telefone,
        @Schema(description = "Obrigatória no cadastro; na edição, deixe vazia para manter a atual.")
        String senha,
        @Schema(description = "ADMIN ou ALMOXARIFE. Se omitido no cadastro, assume ALMOXARIFE.")
        Perfil perfil
) {
}
