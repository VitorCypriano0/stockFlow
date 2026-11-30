package br.com.stockflow.application.DTOs;

import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Perfil;
import java.util.Collection;
import java.util.List;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;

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

    public Collection<? extends GrantedAuthority> authorities() {
        return List.of(new SimpleGrantedAuthority(administrador() ? "ROLE_ADMIN" : "ROLE_USER"));
    }
}
