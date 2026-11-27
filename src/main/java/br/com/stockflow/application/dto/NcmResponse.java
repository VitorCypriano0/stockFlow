package br.com.stockflow.application.dto;

import java.time.LocalDate;

/** Classificação fiscal (NCM) devolvida ao front, independente do formato da API externa. */
public record NcmResponse(
        String codigo,
        String descricao,
        LocalDate vigenteDesde,
        LocalDate vigenteAte,
        String atoLegal
) {
}
