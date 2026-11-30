package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.AlmoxarifeAutenticado;
import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class EmpresaAtualService {

    private final AlmoxarifeRepository almoxarifeRepository;

    public EmpresaAtualService(AlmoxarifeRepository almoxarifeRepository) {
        this.almoxarifeRepository = almoxarifeRepository;
    }

    @Transactional(readOnly = true)
    public Empresa obterEmpresaAtual() {
        Authentication autenticacao = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacao == null
                || !(autenticacao.getPrincipal() instanceof AlmoxarifeAutenticado almoxarifeAutenticado)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Sessão autenticada não encontrada.");
        }
        Almoxarife almoxarife = almoxarifeRepository.findById(almoxarifeAutenticado.id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Almoxarife autenticado não encontrado."));
        Empresa empresa = almoxarife.getEmpresa();
        if (empresa == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O almoxarife autenticado ainda não está associado a uma empresa.");
        }
        return empresa;
    }
}
