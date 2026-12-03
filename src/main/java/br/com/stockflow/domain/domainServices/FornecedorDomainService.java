package br.com.stockflow.domain.domainServices;

import br.com.stockflow.domain.repository.FornecedorRepository;
import br.com.stockflow.domain.valueobject.CNPJ;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class FornecedorDomainService {

    private final FornecedorRepository repository;

    public void validarUnicidade(Long idAtual, CNPJ cnpj, Long empresaId) {
        if (cnpj == null) {
            return;
        }

        boolean cnpjEmUso = idAtual == null
                ? repository.existsByCnpj_CnpjAndEmpresa_Id(cnpj.valor(), empresaId)
                : repository.existsByCnpj_CnpjAndEmpresa_IdAndIdNot(cnpj.valor(), empresaId, idAtual);
        if (cnpjEmUso) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Esta empresa já tem um fornecedor com este CNPJ."
            );
        }
    }
}
