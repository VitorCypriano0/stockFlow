package br.com.stockflow.infra.dto;

import br.com.stockflow.application.DTOs.NcmResponse;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.time.LocalDate;
import java.util.stream.Collectors;
import java.util.stream.Stream;

public record NcmExternalResponse(
        String codigo,
        String descricao,
        @JsonProperty("data_inicio") String dataInicio,
        @JsonProperty("data_fim") String dataFim,
        @JsonProperty("tipo_ato") String tipoAto,
        @JsonProperty("numero_ato") String numeroAto,
        @JsonProperty("ano_ato") String anoAto
) {

    public NcmResponse paraResposta() {
        String atoLegal = Stream.of(tipoAto, numeroAto, anoAto)
                .filter(valor -> valor != null && !valor.isBlank())
                .collect(Collectors.joining(" "));
        return new NcmResponse(
                codigo,
                descricao,
                dataInicio == null ? null : LocalDate.parse(dataInicio),
                dataFim == null ? null : LocalDate.parse(dataFim),
                atoLegal.isBlank() ? null : atoLegal
        );
    }
}
