package br.com.stockflow.domain.domainServices;

import br.com.stockflow.domain.repository.ItemRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class ItemDomainService {

    private final ItemRepository repository;

    public void validarUnicidade(String codigo, Long empresaId, Long idAtual) {
        boolean codigoEmUso = idAtual == null
                ? repository.existsByCodigoIgnoreCaseAndEmpresa_Id(codigo, empresaId)
                : repository.existsByCodigoIgnoreCaseAndEmpresa_IdAndIdNot(codigo, empresaId, idAtual);
        if (codigoEmUso) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um item com este código.");
        }
    }
}
