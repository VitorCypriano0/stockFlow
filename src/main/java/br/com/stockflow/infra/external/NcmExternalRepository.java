package br.com.stockflow.infra.external;

import br.com.stockflow.application.DTOs.NcmResponse;
import br.com.stockflow.domain.interfaces.ConsultaNcmPort;
import br.com.stockflow.infra.dto.NcmExternalResponse;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Component
public class NcmExternalRepository implements ConsultaNcmPort {

    private static final Duration TIMEOUT = Duration.ofSeconds(5);
    private static final TypeReference<List<NcmExternalResponse>> LISTA_NCM = new TypeReference<>() { };

    private final HttpClient httpClient;
    private final ObjectMapper objectMapper = new ObjectMapper();
    private final String baseUrl;

    public NcmExternalRepository(
            @Value("${integracao.brasilapi.ncm-url:https://brasilapi.com.br/api/ncm/v1}") String baseUrl
    ) {
        this.httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build();
        this.baseUrl = baseUrl.replaceAll("/+$", "");
    }

    @Override
    public Optional<NcmResponse> buscarPorCodigo(String codigoOitoDigitos) {
        HttpResponse<String> resposta = requisitar(baseUrl + "/" + codigoOitoDigitos);
        if (resposta.statusCode() == 404) {
            return Optional.empty();
        }
        validarStatus(resposta.statusCode());
        try {
            return Optional.of(objectMapper.readValue(resposta.body(), NcmExternalResponse.class).paraResposta());
        } catch (IOException erro) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "A resposta da consulta NCM está inválida.", erro);
        }
    }

    @Override
    public List<NcmResponse> pesquisarPorTermo(String termo) {
        String consulta = URLEncoder.encode(termo, StandardCharsets.UTF_8);
        HttpResponse<String> resposta = requisitar(baseUrl + "?search=" + consulta);
        validarStatus(resposta.statusCode());
        try {
            return objectMapper.readValue(resposta.body(), LISTA_NCM).stream()
                    .map(NcmExternalResponse::paraResposta)
                    .toList();
        } catch (IOException erro) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "A resposta da pesquisa NCM está inválida.", erro);
        }
    }

    private HttpResponse<String> requisitar(String url) {
        HttpRequest requisicao = HttpRequest.newBuilder(URI.create(url))
                .timeout(TIMEOUT)
                .header("Accept", "application/json")
                .GET()
                .build();
        try {
            return httpClient.send(requisicao, HttpResponse.BodyHandlers.ofString(StandardCharsets.UTF_8));
        } catch (InterruptedException erro) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "A consulta NCM foi interrompida.", erro);
        } catch (IOException erro) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY, "Não foi possível consultar a tabela NCM.", erro);
        }
    }

    private static void validarStatus(int status) {
        if (status < 200 || status >= 300) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "O serviço de consulta NCM respondeu com HTTP " + status + ".",
                    new IllegalStateException("Resposta HTTP não bem-sucedida.")
            );
        }
    }
}
