package br.com.stockflow.presentation;

import br.com.stockflow.application.DTOs.AlmoxarifeResponse;
import br.com.stockflow.application.DTOs.EmpresaAdministradorRequest;
import br.com.stockflow.application.DTOs.EmpresaAdministradorResponse;
import br.com.stockflow.application.DTOs.LoginRequest;
import br.com.stockflow.application.DTOs.LoginResponse;
import br.com.stockflow.application.services.AutenticacaoService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AutenticacaoService autenticacaoService;

    public AuthController(AutenticacaoService autenticacaoService) {
        this.autenticacaoService = autenticacaoService;
    }

    /** Endpoint público do login; retorna o token JWT quando e-mail e senha são válidos. */
    @PostMapping("/login")
    public LoginResponse entrar(@Valid @RequestBody LoginRequest requisicao) {
        return autenticacaoService.entrar(requisicao);
    }

    @GetMapping("/me")
    @SecurityRequirement(name = "bearerAuth")
    public AlmoxarifeResponse buscarAlmoxarifeAutenticado() {
        return autenticacaoService.perfilDoUsuarioLogado();
    }

    /** Primeiro cadastro cria a empresa e seu almoxarife; registros antigos podem definir a senha. */
    @PostMapping("/registrar")
    public ResponseEntity<EmpresaAdministradorResponse> registrar(
            @Valid @RequestBody EmpresaAdministradorRequest requisicao
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(autenticacaoService.registrarEmpresa(requisicao));
    }

    @PostMapping("/logout")
    @SecurityRequirement(name = "bearerAuth")
    public ResponseEntity<Void> sair() {
        autenticacaoService.sair();
        return ResponseEntity.noContent().build();
    }
}
