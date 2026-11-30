package br.com.stockflow.application.DTOs;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record ItemRequest(
        @NotBlank String codigo,
        @NotBlank String nome,
        String descricao,
        @NotBlank String unidade,
        @Schema(description = "Código NCM com 8 dígitos (com ou sem pontos). Opcional; quando informado, é conferido na BrasilAPI.",
                example = "8471.30.12")
        String ncm,
        @NotNull @Min(0) Integer estoqueMinimo,
        @NotNull Long fornecedorId
) {
}
