package br.com.stockflow.application.services;

import br.com.stockflow.application.dto.AlmoxarifeAutenticado;
import br.com.stockflow.application.dto.HistoricoResponse;
import br.com.stockflow.application.dto.MovimentacaoRequest;
import br.com.stockflow.application.dto.MovimentacaoResponse;
import br.com.stockflow.application.exceptions.RecursoNaoEncontradoException;
import br.com.stockflow.application.exceptions.RegraNegocioException;
import br.com.stockflow.application.ports.UsuarioLogadoPort;
import br.com.stockflow.application.usecases.MovimentacaoUseCase;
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
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Entradas e saídas de estoque. A validação de saldo mora no domínio
 * (Item.darSaida); aqui o serviço orquestra a operação e grava a auditoria.
 */
@Service
public class MovimentacaoService implements MovimentacaoUseCase {

    private final MovimentacaoRepository movimentacaoRepository;
    private final MovimentacaoHistoricoRepository auditoriaRepository;
    private final ItemRepository itemRepository;
    private final AlmoxarifeRepository almoxarifeRepository;
    private final UsuarioLogadoPort usuarioLogado;

    public MovimentacaoService(
            MovimentacaoRepository movimentacaoRepository,
            MovimentacaoHistoricoRepository auditoriaRepository,
            ItemRepository itemRepository,
            AlmoxarifeRepository almoxarifeRepository,
            UsuarioLogadoPort usuarioLogado
    ) {
        this.movimentacaoRepository = movimentacaoRepository;
        this.auditoriaRepository = auditoriaRepository;
        this.itemRepository = itemRepository;
        this.almoxarifeRepository = almoxarifeRepository;
        this.usuarioLogado = usuarioLogado;
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimentacaoResponse> listar() {
        return movimentacaoRepository.findAllByEmpresaId(usuarioLogado.obter().empresaId()).stream()
                .map(this::paraResposta)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public MovimentacaoResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Override
    @Transactional
    public MovimentacaoResponse registrar(MovimentacaoRequest requisicao) {
        Almoxarife responsavel = responsavelAtual();
        Item item = itemAtivoDaEmpresa(requisicao.itemId(), responsavel.getEmpresa().getId());

        Movimentacao movimentacao = new Movimentacao();
        movimentacao.setEmpresa(responsavel.getEmpresa());
        movimentacao.setAlmoxarife(responsavel);
        movimentacao.setItem(item);
        movimentacao.setTipo(requisicao.tipo());
        movimentacao.setQuantidade(requisicao.quantidade());
        movimentacao.setObservacao(Normalizador.textoOpcional(requisicao.observacao()));
        movimentacao.setDataHora(LocalDateTime.now());
        movimentacao.aplicarNoEstoque();

        itemRepository.save(item);
        movimentacao = movimentacaoRepository.save(movimentacao);
        auditar(movimentacao, "CRIADA", responsavel);
        return paraResposta(movimentacao);
    }

    @Override
    @Transactional
    public MovimentacaoResponse corrigir(Long id, MovimentacaoRequest requisicao) {
        Almoxarife responsavel = responsavelAtual();
        Movimentacao movimentacao = daEmpresaAtual(id);
        exigirAtiva(movimentacao, "Uma movimentação cancelada não pode ser alterada.");

        movimentacao.estornarDoEstoque();
        itemRepository.save(movimentacao.getItem());

        Item novoItem = itemAtivoDaEmpresa(requisicao.itemId(), responsavel.getEmpresa().getId());
        movimentacao.setItem(novoItem);
        movimentacao.setTipo(requisicao.tipo());
        movimentacao.setQuantidade(requisicao.quantidade());
        movimentacao.setObservacao(Normalizador.textoOpcional(requisicao.observacao()));
        movimentacao.aplicarNoEstoque();

        itemRepository.save(novoItem);
        movimentacao = movimentacaoRepository.save(movimentacao);
        auditar(movimentacao, "ATUALIZADA", responsavel);
        return paraResposta(movimentacao);
    }

    @Override
    @Transactional
    public void cancelar(Long id) {
        Almoxarife responsavel = responsavelAtual();
        Movimentacao movimentacao = daEmpresaAtual(id);
        exigirAtiva(movimentacao, "Esta movimentação já foi cancelada.");

        movimentacao.estornarDoEstoque();
        movimentacao.setAtiva(false);
        itemRepository.save(movimentacao.getItem());
        movimentacaoRepository.save(movimentacao);
        auditar(movimentacao, "CANCELADA", responsavel);
    }

    @Override
    @Transactional(readOnly = true)
    public List<HistoricoResponse> listarAuditoria() {
        return auditoriaRepository.findAllByEmpresaId(usuarioLogado.obter().empresaId()).stream()
                .map(this::paraResposta)
                .toList();
    }

    /** Auditoria automática: o cliente da API nunca informa quem fez nem quando. */
    private void auditar(Movimentacao movimentacao, String acao, Almoxarife responsavel) {
        MovimentacaoHistorico registro = new MovimentacaoHistorico();
        registro.setMovimentacaoId(movimentacao.getId());
        registro.setAcao(acao);
        registro.setTipo(movimentacao.getTipo().name());
        registro.setItemNome(movimentacao.getItem().getNome());
        registro.setQuantidade(movimentacao.getQuantidade());
        registro.setAlmoxarifeId(responsavel.getId());
        registro.setAlmoxarifeNome(responsavel.getNome());
        registro.setEmpresa(movimentacao.getEmpresa());
        registro.setDataHora(LocalDateTime.now());
        registro.setObservacao(movimentacao.getObservacao());
        auditoriaRepository.save(registro);
    }

    private Almoxarife responsavelAtual() {
        AlmoxarifeAutenticado atual = usuarioLogado.obter();
        return almoxarifeRepository.findByIdAndEmpresaId(atual.id(), atual.empresaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Almoxarife autenticado não encontrado."));
    }

    private Movimentacao daEmpresaAtual(Long id) {
        return movimentacaoRepository.findByIdAndEmpresaId(id, usuarioLogado.obter().empresaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Movimentação não encontrada."));
    }

    private Item itemAtivoDaEmpresa(Long itemId, Long empresaId) {
        Item item = itemRepository.findByIdAndEmpresaId(itemId, empresaId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Item não encontrado."));
        if (!item.isAtivo()) {
            throw new RegraNegocioException("Selecione um item ativo.");
        }
        return item;
    }

    private void exigirAtiva(Movimentacao movimentacao, String mensagem) {
        if (!movimentacao.isAtiva()) {
            throw new RegraNegocioException(mensagem);
        }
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
