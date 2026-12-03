package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.EmpresaAdministradorRequest;
import br.com.stockflow.application.DTOs.EmpresaAdministradorResponse;
import br.com.stockflow.domain.domainServices.AlmoxarifeDomainService;
import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.repository.EmpresaRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Registra uma empresa junto ao primeiro administrador. */
@Service
public class CadastroEmpresaService {

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private AlmoxarifeRepository almoxarifeRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AlmoxarifeDomainService almoxarifeDomainService;

    @Transactional
    public EmpresaAdministradorResponse abrirEmpresa(EmpresaAdministradorRequest dados) {
        var cpf = Normalizador.cpfValido(dados.cpf());
        String email = Normalizador.email(dados.email());
        Normalizador.exigirSenhaForte(dados.senha());
        almoxarifeDomainService.validarUnicidade(null, email, cpf);

        Empresa empresa = empresaRepository.save(new Empresa(Normalizador.textoObrigatorio(dados.empresaNome())));
        Almoxarife administrador = new Almoxarife(
                Normalizador.textoObrigatorio(dados.nome()),
                cpf,
                email,
                Normalizador.textoOpcional(dados.telefone()),
                passwordEncoder.encode(dados.senha()),
                "ROLE_ADMIN",
                empresa
        );
        administrador = almoxarifeRepository.save(administrador);
        return new EmpresaAdministradorResponse(
                empresa.getId(), empresa.getNome(),
                administrador.getId(), administrador.getNome(), administrador.getEmail()
        );
    }
}
