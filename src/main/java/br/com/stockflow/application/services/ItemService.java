package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.ItemRequest;
import br.com.stockflow.application.DTOs.ItemResponse;
import br.com.stockflow.application.DTOs.NcmResponse;
import br.com.stockflow.domain.domainServices.ItemDomainService;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.entities.Fornecedor;
import br.com.stockflow.domain.entities.Item;
import br.com.stockflow.domain.repository.EmpresaRepository;
import br.com.stockflow.domain.repository.FornecedorRepository;
import br.com.stockflow.domain.repository.ItemRepository;
import java.util.List;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class ItemService {

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private FornecedorRepository fornecedorRepository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private AlmoxarifeService almoxarifeService;

    @Autowired
    private ItemDomainService itemDomainService;

    @Autowired
    private NcmService ncm;

    @Transactional(readOnly = true)
    public List<ItemResponse> listar() {
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        return itemRepository.findAllByEmpresa_IdOrderByNomeAsc(empresaId).stream()
                .map(this::paraResposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public ItemResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Transactional
    public ItemResponse criar(ItemRequest requisicao) {
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        Empresa empresa = empresaRepository.findById(empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa não encontrada."));
        String codigo = codigoNormalizado(requisicao.codigo());
        itemDomainService.validarUnicidade(codigo, empresaId, null);
        Fornecedor fornecedor = fornecedorAtivoDaEmpresa(requisicao.fornecedorId(), empresaId);

        Item item = new Item(
                codigo,
                Normalizador.textoObrigatorio(requisicao.nome()),
                Normalizador.textoOpcional(requisicao.descricao()),
                requisicao.unidade(),
                requisicao.estoqueMinimo(),
                fornecedor,
                empresa
        );
        aplicarClassificacaoFiscal(item, requisicao.ncm());
        return paraResposta(itemRepository.save(item));
    }

    @Transactional
    public ItemResponse atualizar(Long id, ItemRequest requisicao) {
        Item item = daEmpresaAtual(id);
        Long empresaId = item.getEmpresa().getId();
        String codigo = codigoNormalizado(requisicao.codigo());
        itemDomainService.validarUnicidade(codigo, empresaId, id);
        Fornecedor fornecedor = fornecedorAtivoDaEmpresa(requisicao.fornecedorId(), empresaId);
        item.atualizarCadastro(
                codigo,
                Normalizador.textoObrigatorio(requisicao.nome()),
                Normalizador.textoOpcional(requisicao.descricao()),
                requisicao.unidade(),
                requisicao.estoqueMinimo(),
                fornecedor
        );
        aplicarClassificacaoFiscal(item, requisicao.ncm());
        return paraResposta(itemRepository.save(item));
    }

    @Transactional
    public void desativar(Long id) {
        Item item = daEmpresaAtual(id);
        item.setAtivo(false);
        itemRepository.save(item);
    }

    private Fornecedor fornecedorAtivoDaEmpresa(Long fornecedorId, Long empresaId) {
        return fornecedorRepository.findByIdAndEmpresa_Id(fornecedorId, empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Fornecedor não encontrado."));
    }

    /** A integração fiscal é disparada pelo caso de uso de salvar um item. */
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
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        return itemRepository.findByIdAndEmpresa_Id(id, empresaId)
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
