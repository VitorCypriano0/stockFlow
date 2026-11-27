package br.com.stockflow.application.ports;

import br.com.stockflow.application.dto.NcmResponse;
import java.util.List;
import java.util.Optional;

/**
 * Porta de saída para a tabela NCM (Nomenclatura Comum do Mercosul).
 * A aplicação não sabe qual provedor responde; a infraestrutura decide (hoje, BrasilAPI).
 * Implementações lançam IntegracaoExternaException quando o serviço não responde.
 */
public interface ConsultaNcmPort {

    /** @param codigoOitoDigitos código só com números, ex.: "84713012" */
    Optional<NcmResponse> buscarPorCodigo(String codigoOitoDigitos);

    List<NcmResponse> pesquisarPorTermo(String termo);
}
