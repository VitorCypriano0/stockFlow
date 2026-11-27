package br.com.stockflow.application.dto;

import br.com.stockflow.domain.entities.Perfil;

public record AlmoxarifeResponse(
        Long id,
        String nome,
        String cpf,
        String email,
        String telefone,
        boolean ativo,
        boolean bloqueado,
        Perfil perfil,
        Long empresaId,
        String empresaNome
) {
}
