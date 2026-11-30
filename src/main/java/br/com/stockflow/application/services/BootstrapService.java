package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.BootstrapRequest;
import br.com.stockflow.application.DTOs.BootstrapResponse;
import br.com.stockflow.application.DTOs.EmpresaAdministradorRequest;
import br.com.stockflow.application.DTOs.EmpresaAdministradorResponse;
import org.springframework.stereotype.Service;

@Service
public class BootstrapService {

    private final InstalacaoService instalacaoService;

    public BootstrapService(InstalacaoService instalacaoService) {
        this.instalacaoService = instalacaoService;
    }

    public synchronized BootstrapResponse criarAdministrador(
            String chaveRecebida,
            BootstrapRequest requisicao
    ) {
        EmpresaAdministradorResponse criada = instalacaoService.criarEmpresaComAdministrador(
                chaveRecebida,
                new EmpresaAdministradorRequest(
                        requisicao.empresaNome(),
                        requisicao.nome(),
                        requisicao.cpf(),
                        requisicao.email(),
                        requisicao.telefone(),
                        requisicao.senha()
                )
        );
        return new BootstrapResponse(
                criada.empresaId(),
                criada.empresaNome(),
                criada.administradorId(),
                criada.administradorNome(),
                criada.administradorEmail()
        );
    }
}
