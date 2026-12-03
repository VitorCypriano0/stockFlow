package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.AlmoxarifeAutenticado;
import br.com.stockflow.application.DTOs.HistoricoResponse;
import br.com.stockflow.application.DTOs.MovimentacaoRequest;
import br.com.stockflow.application.DTOs.MovimentacaoResponse;
import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Item;
import br.com.stockflow.domain.entities.Movimentacao;
import br.com.stockflow.domain.entities.MovimentacaoHistorico;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.repository.ItemRepository;
import br.com.stockflow.domain.repository.MovimentacaoHistoricoRepository;
import br.com.stockflow.domain.repository.MovimentacaoRepository;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Casos de uso de estoque; as transições e invariantes ficam nas entidades. */
@Service
public class MovimentacaoService {

    @Autowired
    private MovimentacaoRepository movimentacaoRepository;

    @Autowired
    private MovimentacaoHistoricoRepository auditoriaRepository;

    @Autowired
    private ItemRepository itemRepository;

    @Autowired
    private AlmoxarifeRepository almoxarifeRepository;

    @Autowired
    private AlmoxarifeService almoxarifeService;

    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> listar() {
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        return movimentacaoRepository.findAllByEmpresa_IdOrderByDataHoraDesc(empresaId).stream()
                .map(this::paraResposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public MovimentacaoResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Transactional
    public MovimentacaoResponse registrar(MovimentacaoRequest requisicao) {
        Almoxarife responsavel = responsavelAtual();
        Item item = itemDaEmpresa(requisicao.itemId(), responsavel.getEmpresa().getId());
        Movimentacao movimentacao = new Movimentacao(
                item,
                responsavel,
                responsavel.getEmpresa(),
                requisicao.tipo(),
                requisicao.quantidade(),
                Normalizador.textoOpcional(requisicao.observacao()),
                LocalDateTime.now()
        );
        movimentacao.aplicarNoEstoque();

        itemRepository.save(item);
        movimentacao = movimentacaoRepository.save(movimentacao);
        auditar(movimentacao, "CRIADA", responsavel);
        return paraResposta(movimentacao);
    }

    @Transactional
    public MovimentacaoResponse corrigir(Long id, MovimentacaoRequest requisicao) {
        Almoxarife responsavel = responsavelAtual();
        Movimentacao movimentacao = daEmpresaAtual(id);
        Item novoItem = itemDaEmpresa(requisicao.itemId(), responsavel.getEmpresa().getId());
        Item itemAnterior = movimentacao.corrigir(
                novoItem,
                requisicao.tipo(),
                requisicao.quantidade(),
                Normalizador.textoOpcional(requisicao.observacao())
        );

        itemRepository.save(itemAnterior);
        if (!itemAnterior.getId().equals(novoItem.getId())) {
            itemRepository.save(novoItem);
        }
        movimentacao = movimentacaoRepository.save(movimentacao);
        auditar(movimentacao, "ATUALIZADA", responsavel);
        return paraResposta(movimentacao);
    }

    @Transactional
    public void cancelar(Long id) {
        Almoxarife responsavel = responsavelAtual();
        Movimentacao movimentacao = daEmpresaAtual(id);
        movimentacao.cancelar();
        itemRepository.save(movimentacao.getItem());
        movimentacaoRepository.save(movimentacao);
        auditar(movimentacao, "CANCELADA", responsavel);
    }

    @Transactional(readOnly = true)
    public List<HistoricoResponse> listarAuditoria() {
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        return auditoriaRepository.findAllByEmpresa_IdOrderByDataHoraDesc(empresaId).stream()
                .map(this::paraResposta)
                .toList();
    }

    private void auditar(Movimentacao movimentacao, String acao, Almoxarife responsavel) {
        auditoriaRepository.save(new MovimentacaoHistorico(movimentacao, acao, responsavel));
    }

    private Almoxarife responsavelAtual() {
        AlmoxarifeAutenticado atual = almoxarifeService.getAlmoxarifeLogado();
        return almoxarifeRepository.findByIdAndEmpresa_Id(atual.id(), atual.empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Almoxarife autenticado não encontrado."));
    }

    private Movimentacao daEmpresaAtual(Long id) {
        Long empresaId = almoxarifeService.getAlmoxarifeLogado().empresaId();
        return movimentacaoRepository.findByIdAndEmpresa_Id(id, empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Movimentação não encontrada."));
    }

    private Item itemDaEmpresa(Long itemId, Long empresaId) {
        return itemRepository.findByIdAndEmpresa_Id(itemId, empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Item não encontrado."));
    }

    private MovimentacaoResponse paraResposta(Movimentacao movimentacao) {
        return new MovimentacaoResponse(
                movimentacao.getId(),
                movimentacao.getItem().getId(),
                movimentacao.getItem().getNome(),
                movimentacao.getAlmoxarife().getId(),
                movimentacao.getAlmoxarife().getNome(),
                movimentacao.getTipo(),
                movimentacao.getQuantidade(),
                movimentacao.getDataHora(),
                movimentacao.getObservacao(),
                movimentacao.isAtiva()
        );
    }

    private HistoricoResponse paraResposta(MovimentacaoHistorico registro) {
        return new HistoricoResponse(
                registro.getId(),
                registro.getMovimentacaoId(),
                registro.getAcao(),
                registro.getTipo(),
                registro.getItemNome(),
                registro.getQuantidade(),
                registro.getAlmoxarifeId(),
                registro.getAlmoxarifeNome(),
                registro.getDataHora(),
                registro.getObservacao()
        );
    }
}
