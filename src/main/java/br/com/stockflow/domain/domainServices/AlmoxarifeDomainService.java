package br.com.stockflow.domain.domainServices;

import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.valueobject.CPF;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

@Component
@RequiredArgsConstructor
public class AlmoxarifeDomainService {

    private final AlmoxarifeRepository repository;

    public void validarUnicidade(Long idAtual, String email, CPF cpf) {
        boolean emailEmUso = idAtual == null
                ? repository.existsByEmailIgnoreCase(email)
                : repository.existsByEmailIgnoreCaseAndIdNot(email, idAtual);
        if (emailEmUso) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail.");
        }

        boolean cpfEmUso = idAtual == null
                ? repository.existsByCpf_Cpf(cpf.valor())
                : repository.existsByCpf_CpfAndIdNot(cpf.valor(), idAtual);
        if (cpfEmUso) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com este CPF.");
        }
    }

    public void validarPrimeiroAdministrador() {
        if (repository.existsByRole("ROLE_ADMIN")) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "O bootstrap já foi concluído. Já existe um administrador no sistema."
            );
        }
    }
}
