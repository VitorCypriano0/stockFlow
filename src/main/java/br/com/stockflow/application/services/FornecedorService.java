package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.FornecedorRequest;
import br.com.stockflow.application.DTOs.FornecedorResponse;
import br.com.stockflow.domain.domainServices.FornecedorDomainService;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.entities.Fornecedor;
import br.com.stockflow.domain.repository.EmpresaRepository;
import br.com.stockflow.domain.repository.FornecedorRepository;
import br.com.stockflow.domain.valueobject.CNPJ;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FornecedorService {

    @Autowired
    private FornecedorRepository repository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private AlmoxarifeService almoxarifeService;

    @Autowired
    private FornecedorDomainService fornecedorDomainService;

    @Transactional(readOnly = true)
    public List<FornecedorResponse> listar() {
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        return repository.findAllByEmpresa_IdOrderByNomeAsc(empresaId).stream()
                .map(this::paraResposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public FornecedorResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Transactional
    public FornecedorResponse criar(FornecedorRequest requisicao) {
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa não encontrada."));
        CNPJ cnpj = cnpjValidoOpcional(requisicao.cnpj());
        fornecedorDomainService.validarUnicidade(null, cnpj, empresaId);

        Fornecedor fornecedor = new Fornecedor(
                Normalizador.textoObrigatorio(requisicao.nome()),
                cnpj,
                Normalizador.textoOpcional(requisicao.contato()),
                Normalizador.textoOpcional(requisicao.telefone()),
                emailOpcional(requisicao.email()),
                empresa
        );
        return paraResposta(repository.save(fornecedor));
    }

    @Transactional
    public FornecedorResponse atualizar(Long id, FornecedorRequest requisicao) {
        Fornecedor fornecedor = daEmpresaAtual(id);
        CNPJ cnpj = cnpjValidoOpcional(requisicao.cnpj());
        fornecedorDomainService.validarUnicidade(id, cnpj, fornecedor.getEmpresa().getId());
        fornecedor.atualizarDados(
                Normalizador.textoObrigatorio(requisicao.nome()),
                cnpj,
                Normalizador.textoOpcional(requisicao.contato()),
                Normalizador.textoOpcional(requisicao.telefone()),
                emailOpcional(requisicao.email())
        );
        return paraResposta(repository.save(fornecedor));
    }

    @Transactional
    public void desativar(Long id) {
        Fornecedor fornecedor = daEmpresaAtual(id);
        fornecedor.setAtivo(false);
        repository.save(fornecedor);
    }

    private Fornecedor daEmpresaAtual(Long id) {
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        return repository.findByIdAndEmpresa_Id(id, empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fornecedor não encontrado."));
    }

    private CNPJ cnpjValidoOpcional(String valor) {
        if (valor == null || valor.isBlank()) {
            return null;
        }
        return new CNPJ(valor);
    }

    private String emailOpcional(String valor) {
        String email = Normalizador.textoOpcional(valor);
        return email == null ? null : Normalizador.email(email);
    }

    private FornecedorResponse paraResposta(Fornecedor fornecedor) {
        return new FornecedorResponse(
                fornecedor.getId(),
                fornecedor.getNome(),
                fornecedor.getCnpj() == null ? null : fornecedor.getCnpj().valor(),
                fornecedor.getContato(),
                fornecedor.getTelefone(),
                fornecedor.getEmail(),
                fornecedor.isAtivo()
        );
    }
}
