package br.com.stockflow.presentation;

import br.com.stockflow.application.DTOs.HistoricoResponse;
import br.com.stockflow.application.services.MovimentacaoService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/historico")
@SecurityRequirement(name = "bearerAuth")
public class HistoricoController {

    private final MovimentacaoService service;

    public HistoricoController(MovimentacaoService service) {
        this.service = service;
    }

    @GetMapping
    public List<HistoricoResponse> listar() {
        return service.listarAuditoria();
    }
}
