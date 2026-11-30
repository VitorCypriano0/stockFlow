package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.FornecedorRequest;
import br.com.stockflow.application.DTOs.FornecedorResponse;
import br.com.stockflow.domain.interfaces.UsuarioLogadoPort;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.entities.Fornecedor;
import br.com.stockflow.domain.repository.EmpresaRepository;
import br.com.stockflow.domain.repository.FornecedorRepository;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class FornecedorService {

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

    @Transactional(readOnly = true)
    public List<FornecedorResponse> listar() {
        return repository.findAllByEmpresa_IdOrderByNomeAsc(usuarioLogado.obter().empresaId()).stream()
                .map(this::paraResposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public FornecedorResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Transactional
    public FornecedorResponse criar(FornecedorRequest requisicao) {
        Long empresaId = usuarioLogado.obter().empresaId();
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa não encontrada."));
        String cnpj = cnpjNormalizado(requisicao.cnpj());
        garantirCnpjLivre(cnpj, null, empresaId);

        Fornecedor fornecedor = new Fornecedor();
        fornecedor.setEmpresa(empresa);
        preencher(fornecedor, requisicao, cnpj);
        return paraResposta(repository.save(fornecedor));
    }

    @Transactional
    public FornecedorResponse atualizar(Long id, FornecedorRequest requisicao) {
        Fornecedor fornecedor = daEmpresaAtual(id);
        Long empresaId = usuarioLogado.obter().empresaId();
        String cnpj = cnpjNormalizado(requisicao.cnpj());
        garantirCnpjLivre(cnpj, id, empresaId);
        preencher(fornecedor, requisicao, cnpj);
        return paraResposta(repository.save(fornecedor));
    }

    @Transactional
    public void desativar(Long id) {
        Fornecedor fornecedor = daEmpresaAtual(id);
        fornecedor.setAtivo(false);
        repository.save(fornecedor);
    }

    private Fornecedor daEmpresaAtual(Long id) {
        return repository.findByIdAndEmpresa_Id(id, usuarioLogado.obter().empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fornecedor não encontrado."));
    }

    private void garantirCnpjLivre(String cnpj, Long idAtual, Long empresaId) {
        if (cnpj == null) {
            return;
        }
        boolean cnpjEmUso = idAtual == null
                ? repository.existsByCnpjIgnoreCaseAndEmpresa_Id(cnpj, empresaId)
                : repository.existsByCnpjIgnoreCaseAndEmpresa_IdAndIdNot(cnpj, empresaId, idAtual);
        if (cnpjEmUso) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Esta empresa já tem um fornecedor com este CNPJ.");
        }
    }

    private String cnpjNormalizado(String cnpj) {
        String digitos = Normalizador.somenteDigitos(cnpj);
        if (digitos.isEmpty()) {
            return null;
        }
        if (digitos.length() != 14) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O CNPJ deve ter 14 dígitos.");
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
