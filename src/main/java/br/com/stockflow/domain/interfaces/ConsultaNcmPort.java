package br.com.stockflow.domain.interfaces;

import br.com.stockflow.application.DTOs.NcmResponse;
import java.util.List;
import java.util.Optional;

public interface ConsultaNcmPort {

    Optional<NcmResponse> buscarPorCodigo(String codigoOitoDigitos);

    List<NcmResponse> pesquisarPorTermo(String termo);
}
