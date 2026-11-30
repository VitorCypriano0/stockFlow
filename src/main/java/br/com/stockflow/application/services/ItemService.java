package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.ItemRequest;
import br.com.stockflow.application.DTOs.ItemResponse;
import br.com.stockflow.application.DTOs.NcmResponse;
import br.com.stockflow.domain.interfaces.UsuarioLogadoPort;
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
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ItemService {

    private final ItemRepository itemRepository;
    private final FornecedorRepository fornecedorRepository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioLogadoPort usuarioLogado;
    private final NcmService ncm;

    public ItemService(
            ItemRepository itemRepository,
            FornecedorRepository fornecedorRepository,
            EmpresaRepository empresaRepository,
            UsuarioLogadoPort usuarioLogado,
            NcmService ncm
    ) {
        this.itemRepository = itemRepository;
        this.fornecedorRepository = fornecedorRepository;
        this.empresaRepository = empresaRepository;
        this.usuarioLogado = usuarioLogado;
        this.ncm = ncm;
    }

    @Transactional(readOnly = true)
    public List<ItemResponse> listar() {
        return itemRepository.findAllByEmpresa_IdOrderByNomeAsc(usuarioLogado.obter().empresaId()).stream()
                .map(this::paraResposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public ItemResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Transactional
    public ItemResponse criar(ItemRequest requisicao) {
        Long empresaId = usuarioLogado.obter().empresaId();
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa não encontrada."));
        String codigo = codigoNormalizado(requisicao.codigo());
        if (itemRepository.existsByCodigoIgnoreCaseAndEmpresa_Id(codigo, empresaId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Já existe um item com este código.");
        }

        Item item = new Item();
        item.setEmpresa(empresa);
        preencher(item, requisicao, codigo, empresaId);
        return paraResposta(itemRepository.save(item));
    }

    @Transactional
    public ItemResponse atualizar(Long id, ItemRequest requisicao) {
        Item item = daEmpresaAtual(id);
        Long empresaId = item.getEmpresa().getId();
        String codigo = codigoNormalizado(requisicao.codigo());
        if (itemRepository.existsByCodigoIgnoreCaseAndEmpresa_IdAndIdNot(codigo, empresaId, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Outro item já usa este código.");
        }
        preencher(item, requisicao, codigo, empresaId);
        return paraResposta(itemRepository.save(item));
    }

    @Transactional
    public void desativar(Long id) {
        Item item = daEmpresaAtual(id);
        item.setAtivo(false);
        itemRepository.save(item);
    }

    private void preencher(Item destino, ItemRequest origem, String codigo, Long empresaId) {
        Fornecedor fornecedor = fornecedorRepository.findByIdAndEmpresa_Id(origem.fornecedorId(), empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fornecedor não encontrado."));
        if (!fornecedor.isAtivo()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Selecione um fornecedor ativo.");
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
        return itemRepository.findByIdAndEmpresa_Id(id, usuarioLogado.obter().empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item não encontrado."));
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
