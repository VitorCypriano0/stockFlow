package br.com.stockflow.application.dto;

import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Perfil;

/** Dados mínimos da sessão autenticada, disponíveis para os casos de uso. */
public record AlmoxarifeAutenticado(
        Long id,
        String email,
        Long empresaId,
        Perfil perfil,
        Long tokenId
) {
    public static AlmoxarifeAutenticado de(Almoxarife almoxarife, Long tokenId) {
        return new AlmoxarifeAutenticado(
                almoxarife.getId(),
                almoxarife.getEmail(),
                almoxarife.getEmpresa().getId(),
                almoxarife.getPerfil(),
                tokenId
        );
    }

    public boolean administrador() {
        return perfil == Perfil.ADMIN;
    }
}
