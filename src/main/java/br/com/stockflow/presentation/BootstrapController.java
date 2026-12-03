package br.com.stockflow.presentation;

import br.com.stockflow.application.DTOs.BootstrapRequest;
import br.com.stockflow.application.DTOs.BootstrapResponse;
import br.com.stockflow.application.services.AlmoxarifeService;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/bootstrap")
public class BootstrapController {

    @Autowired
    private AlmoxarifeService almoxarifeService;

    @PostMapping("/admin")
    public ResponseEntity<BootstrapResponse> criarAdministrador(
            @RequestHeader(name = "X-Bootstrap-Key", required = false) String chave,
            @Valid @RequestBody BootstrapRequest requisicao
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(almoxarifeService.criarPrimeiroAdministradorDesktop(chave, requisicao));
    }
}
