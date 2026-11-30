package br.com.stockflow.infra.configuration;

import br.com.stockflow.application.DTOs.AlmoxarifeAutenticado;
import br.com.stockflow.domain.interfaces.UsuarioLogadoPort;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Component
public class UsuarioLogadoAdapter implements UsuarioLogadoPort {

    @Override
    public AlmoxarifeAutenticado obter() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null
                || !(autenticacao.getPrincipal() instanceof AlmoxarifeAutenticado almoxarife)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão autenticada não encontrada.");
        }
        return almoxarife;
    }
}
