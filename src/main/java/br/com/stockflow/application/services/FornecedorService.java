package br.com.stockflow.application.services;

import br.com.stockflow.application.dto.FornecedorRequest;
import br.com.stockflow.application.dto.FornecedorResponse;
import br.com.stockflow.application.exceptions.ConflitoException;
import br.com.stockflow.application.exceptions.RecursoNaoEncontradoException;
import br.com.stockflow.application.exceptions.RegraNegocioException;
import br.com.stockflow.application.ports.UsuarioLogadoPort;
import br.com.stockflow.application.usecases.FornecedorUseCase;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.entities.Fornecedor;
import br.com.stockflow.domain.repository.EmpresaRepository;
import br.com.stockflow.domain.repository.FornecedorRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class FornecedorService implements FornecedorUseCase {

    private final FornecedorRepository repository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioLogadoPort usuarioLogado;

    public FornecedorService(
            FornecedorRepository repository,
            EmpresaRepository empresaRepository,
            UsuarioLogadoPort usuarioLogado
    ) {
        this.repository = repository;
        this.empresaRepository = empresaRepository;
        this.usuarioLogado = usuarioLogado;
    }

    @Override
    @Transactional(readOnly = true)
    public List<FornecedorResponse> listar() {
        return repository.findAllByEmpresaId(usuarioLogado.obter().empresaId()).stream()
                .map(this::paraResposta)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public FornecedorResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Override
    @Transactional
    public FornecedorResponse criar(FornecedorRequest requisicao) {
        Long empresaId = usuarioLogado.obter().empresaId();
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada."));
        String cnpj = cnpjNormalizado(requisicao.cnpj());
        garantirCnpjLivre(cnpj, empresaId, null);

        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setEmpresa(empresa);
        preencher(fornecedor, requisicao, cnpj);
        return paraResposta(repository.save(fornecedor));
    }

    @Override
    @Transactional
    public FornecedorResponse atualizar(Long id, FornecedorRequest requisicao) {
        Fornecedor fornecedor = daEmpresaAtual(id);
        String cnpj = cnpjNormalizado(requisicao.cnpj());
        garantirCnpjLivre(cnpj, fornecedor.getEmpresa().getId(), id);
        preencher(fornecedor, requisicao, cnpj);
        return paraResposta(repository.save(fornecedor));
    }

    @Override
    @Transactional
    public void desativar(Long id) {
        Fornecedor fornecedor = daEmpresaAtual(id);
        fornecedor.setAtivo(false);
        repository.save(fornecedor);
    }

    private Fornecedor daEmpresaAtual(Long id) {
        return repository.findByIdAndEmpresaId(id, usuarioLogado.obter().empresaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fornecedor não encontrado."));
    }

    private void garantirCnpjLivre(String cnpj, Long empresaId, Long idAtual) {
        if (cnpj != null && repository.existsCnpjNaEmpresa(cnpj, empresaId, idAtual)) {
            throw new ConflitoException("Esta empresa já tem um fornecedor com este CNPJ.");
        }
    }

    private String cnpjNormalizado(String cnpj) {
        String digitos = Normalizador.somenteDigitos(cnpj);
        if (digitos.isEmpty()) {
            return null;
        }
        if (digitos.length() != 14) {
            throw new RegraNegocioException("O CNPJ deve ter 14 dígitos.");
        }
        return digitos;
    }

    private void preencher(Fornecedor destino, FornecedorRequest origem, String cnpj) {
        destino.setNome(Normalizador.textoObrigatorio(origem.nome()));
        destino.setCnpj(cnpj);
        destino.setContato(Normalizador.textoOpcional(origem.contato()));
        destino.setTelefone(Normalizador.textoOpcional(origem.telefone()));
        destino.setEmail(Normalizador.textoOpcional(origem.email()));
    }

    private FornecedorResponse paraResposta(Fornecedor fornecedor) {
        return new FornecedorResponse(
                fornecedor.getId(),
                fornecedor.getNome(),
                fornecedor.getCnpj(),
                fornecedor.getContato(),
                fornecedor.getTelefone(),
                fornecedor.getEmail(),
                fornecedor.isAtivo()
        );
    }
}
