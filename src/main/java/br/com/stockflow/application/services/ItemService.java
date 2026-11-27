package br.com.stockflow.application.services;

import br.com.stockflow.application.dto.ItemRequest;
import br.com.stockflow.application.dto.ItemResponse;
import br.com.stockflow.application.dto.NcmResponse;
import br.com.stockflow.application.exceptions.ConflitoException;
import br.com.stockflow.application.exceptions.RecursoNaoEncontradoException;
import br.com.stockflow.application.exceptions.RegraNegocioException;
import br.com.stockflow.application.ports.UsuarioLogadoPort;
import br.com.stockflow.application.usecases.ItemUseCase;
import br.com.stockflow.application.usecases.NcmUseCase;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.entities.Fornecedor;
import br.com.stockflow.domain.entities.Item;
import br.com.stockflow.domain.repository.EmpresaRepository;
import br.com.stockflow.domain.repository.FornecedorRepository;
import br.com.stockflow.domain.repository.ItemRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemService implements ItemUseCase {

    private final ItemRepository itemRepository;
    private final FornecedorRepository fornecedorRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioLogadoPort usuarioLogado;
    private final NcmUseCase ncm;

    public ItemService(
            ItemRepository itemRepository,
            FornecedorRepository fornecedorRepository,
            EmpresaRepository empresaRepository,
            UsuarioLogadoPort usuarioLogado,
            NcmUseCase ncm
    ) {
        this.itemRepository = itemRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioLogado = usuarioLogado;
        this.ncm = ncm;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ItemResponse> listar() {
        return itemRepository.findAllByEmpresaId(usuarioLogado.obter().empresaId()).stream()
                .map(this::paraResposta)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public ItemResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Override
    @Transactional
    public ItemResponse criar(ItemRequest requisicao) {
        Long empresaId = usuarioLogado.obter().empresaId();
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada."));
        String codigo = codigoNormalizado(requisicao.codigo());
        if (itemRepository.existsCodigoNaEmpresa(codigo, empresaId, null)) {
            throw new ConflitoException("Já existe um item com este código.");
        }

        Item item = new Item();
        item.setEmpresa(empresa);
        preencher(item, requisicao, codigo, empresaId);
        return paraResposta(itemRepository.save(item));
    }

    @Override
    @Transactional
    public ItemResponse atualizar(Long id, ItemRequest requisicao) {
        Item item = daEmpresaAtual(id);
        Long empresaId = item.getEmpresa().getId();
        String codigo = codigoNormalizado(requisicao.codigo());
        if (itemRepository.existsCodigoNaEmpresa(codigo, empresaId, id)) {
            throw new ConflitoException("Outro item já usa este código.");
        }
        preencher(item, requisicao, codigo, empresaId);
        return paraResposta(itemRepository.save(item));
    }

    @Override
    @Transactional
    public void desativar(Long id) {
        Item item = daEmpresaAtual(id);
        item.setAtivo(false);
        itemRepository.save(item);
    }

    private void preencher(Item destino, ItemRequest origem, String codigo, Long empresaId) {
        Fornecedor fornecedor = fornecedorRepository.findByIdAndEmpresaId(origem.fornecedorId(), empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Fornecedor não encontrado."));
        if (!fornecedor.isAtivo()) {
            throw new RegraNegocioException("Selecione um fornecedor ativo.");
        }

        destino.setCodigo(codigo);
        destino.setNome(Normalizador.textoObrigatorio(origem.nome()));
        destino.setDescricao(Normalizador.textoOpcional(origem.descricao()));
        destino.setUnidade(Normalizador.textoObrigatorio(origem.unidade()).toUpperCase(Locale.ROOT));
        destino.setEstoqueMinimo(origem.estoqueMinimo());
        destino.setFornecedor(fornecedor);
        aplicarClassificacaoFiscal(destino, origem.ncm());
    }

    /**
     * Fluxo de negócio que dispara a integração externa: ao salvar um item com NCM,
     * a API confere o código na tabela oficial e grava a descrição devolvida.
     */
    private void aplicarClassificacaoFiscal(Item item, String ncmInformado) {
        String digitos = Normalizador.somenteDigitos(ncmInformado);
        if (digitos.isEmpty()) {
            item.setNcmCodigo(null);
            item.setNcmDescricao(null);
            return;
        }
        boolean mesmoCodigoJaConferido = item.getNcmDescricao() != null
                && digitos.equals(Normalizador.somenteDigitos(item.getNcmCodigo()));
        if (mesmoCodigoJaConferido) {
            return;
        }
        NcmResponse classificacao = ncm.consultar(digitos);
        item.setNcmCodigo(classificacao.codigo());
        item.setNcmDescricao(classificacao.descricao());
    }

    private Item daEmpresaAtual(Long id) {
        return itemRepository.findByIdAndEmpresaId(id, usuarioLogado.obter().empresaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item não encontrado."));
    }

    private String codigoNormalizado(String codigo) {
        return Normalizador.textoObrigatorio(codigo).toUpperCase(Locale.ROOT);
    }

    private ItemResponse paraResposta(Item item) {
        return new ItemResponse(
                item.getId(),
                item.getCodigo(),
                item.getNome(),
                item.getDescricao(),
                item.getUnidade(),
                item.getNcmCodigo(),
                item.getNcmDescricao(),
                item.getQuantidadeEstoque(),
                item.getEstoqueMinimo(),
                item.abaixoDoMinimo(),
                item.getFornecedor().getId(),
                item.getFornecedor().getNome(),
                item.isAtivo()
        );
    }
}
