package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.EmpresaAdministradorRequest;
import br.com.stockflow.application.DTOs.EmpresaAdministradorResponse;
import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.entities.Perfil;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.repository.EmpresaRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Abre uma nova empresa (tenant) junto com o seu primeiro ADMIN.
 * Reaproveitado pelo bootstrap do desktop e pelo autocadastro do front.
 */
@Service
public class CadastroEmpresaService {

    private final EmpresaRepository empresaRepository;
    private final AlmoxarifeRepository almoxarifeRepository;
    private final PasswordEncoder passwordEncoder;

    public CadastroEmpresaService(
            EmpresaRepository empresaRepository,
            AlmoxarifeRepository almoxarifeRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.empresaRepository = empresaRepository;
        this.almoxarifeRepository = almoxarifeRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public EmpresaAdministradorResponse abrirEmpresa(EmpresaAdministradorRequest dados) {
        String cpf = Normalizador.cpfValido(dados.cpf());
        String email = Normalizador.email(dados.email());
        Normalizador.exigirSenhaForte(dados.senha());

        if (almoxarifeRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com este e-mail.");
        }
        if (almoxarifeRepository.existsByCpfIgnoreCase(cpf)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe uma conta com este CPF.");
        }

        Empresa empresa = empresaRepository.save(new Empresa(Normalizador.textoObrigatorio(dados.empresaNome())));

        Almoxarife administrador = new Almoxarife();
        administrador.setNome(Normalizador.textoObrigatorio(dados.nome()));
        administrador.setCpf(cpf);
        administrador.setEmail(email);
        administrador.setTelefone(Normalizador.textoOpcional(dados.telefone()));
        administrador.setSenhaHash(passwordEncoder.encode(dados.senha()));
        administrador.setPerfil(Perfil.ADMIN);
        administrador.setEmpresa(empresa);
        administrador = almoxarifeRepository.save(administrador);

        return new EmpresaAdministradorResponse(
                empresa.getId(), empresa.getNome(),
                administrador.getId(), administrador.getNome(), administrador.getEmail()
        );
    }
}
