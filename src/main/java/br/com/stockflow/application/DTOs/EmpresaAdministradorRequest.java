package br.com.stockflow.application.DTOs;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Dados para abrir uma empresa já com seu primeiro administrador (cliente JavaFX ou cadastro no login). */
public record EmpresaAdministradorRequest(
        @NotBlank @Size(max = 180) String empresaNome,
        @NotBlank String nome,
        @NotBlank String cpf,
        @NotBlank @Email String email,
        String telefone,
        @NotBlank @Size(min = 8, message = "deve ter pelo menos 8 caracteres") String senha
) {
}
