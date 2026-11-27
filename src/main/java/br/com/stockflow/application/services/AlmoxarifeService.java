package br.com.stockflow.application.services;

import br.com.stockflow.application.dto.AlmoxarifeAutenticado;
import br.com.stockflow.application.dto.AlmoxarifeRequest;
import br.com.stockflow.application.dto.AlmoxarifeResponse;
import br.com.stockflow.application.exceptions.ConflitoException;
import br.com.stockflow.application.exceptions.RecursoNaoEncontradoException;
import br.com.stockflow.application.exceptions.RegraNegocioException;
import br.com.stockflow.application.ports.UsuarioLogadoPort;
import br.com.stockflow.application.usecases.AlmoxarifeUseCase;
import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.entities.Perfil;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.repository.EmpresaRepository;
import java.util.List;
import java.util.Objects;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Gestão da equipe de almoxarifes da empresa (rotas restritas ao perfil ADMIN). */
@Service
public class AlmoxarifeService implements AlmoxarifeUseCase {

    private final AlmoxarifeRepository repository;
    private final EmpresaRepository empresaRepository;
    private final UsuarioLogadoPort usuarioLogado;
    private final PasswordEncoder passwordEncoder;

    public AlmoxarifeService(
            AlmoxarifeRepository repository,
            EmpresaRepository empresaRepository,
            UsuarioLogadoPort usuarioLogado,
            PasswordEncoder passwordEncoder
    ) {
        this.repository = repository;
        this.empresaRepository = empresaRepository;
        this.usuarioLogado = usuarioLogado;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional(readOnly = true)
    public List<AlmoxarifeResponse> listar() {
        return repository.findAllByEmpresaId(usuarioLogado.obter().empresaId()).stream()
                .map(AlmoxarifeService::paraResposta)
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public AlmoxarifeResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Override
    @Transactional
    public AlmoxarifeResponse criar(AlmoxarifeRequest requisicao) {
        AlmoxarifeAutenticado atual = usuarioLogado.obter();
        Empresa empresa = empresaRepository.findById(atual.empresaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Empresa não encontrada."));
        String cpf = Normalizador.cpfValido(requisicao.cpf());
        String email = Normalizador.email(requisicao.email());
        Normalizador.exigirSenhaForte(requisicao.senha());
        garantirDadosUnicos(cpf, email, null);

        Almoxarife novo = new Almoxarife();
        preencher(novo, requisicao, cpf, email);
        novo.setPerfil(requisicao.perfil() == null ? Perfil.ALMOXARIFE : requisicao.perfil());
        novo.setSenhaHash(passwordEncoder.encode(requisicao.senha()));
        novo.setEmpresa(empresa);
        return paraResposta(repository.save(novo));
    }

    @Override
    @Transactional
    public AlmoxarifeResponse atualizar(Long id, AlmoxarifeRequest requisicao) {
        Almoxarife almoxarife = daEmpresaAtual(id);
        String cpf = Normalizador.cpfValido(requisicao.cpf());
        String email = Normalizador.email(requisicao.email());
        garantirDadosUnicos(cpf, email, id);

        if (requisicao.perfil() != null && requisicao.perfil() != almoxarife.getPerfil()) {
            proibirAlteracaoDaPropriaConta(id, "Você não pode alterar o seu próprio perfil.");
            almoxarife.setPerfil(requisicao.perfil());
        }
        preencher(almoxarife, requisicao, cpf, email);
        if (requisicao.senha() != null && !requisicao.senha().isBlank()) {
            Normalizador.exigirSenhaForte(requisicao.senha());
            almoxarife.setSenhaHash(passwordEncoder.encode(requisicao.senha()));
        }
        return paraResposta(repository.save(almoxarife));
    }

    @Override
    @Transactional
    public void desativar(Long id) {
        Almoxarife almoxarife = daEmpresaAtual(id);
        proibirAlteracaoDaPropriaConta(id, "Você não pode desativar a sua própria conta.");
        almoxarife.setAtivo(false);
        repository.save(almoxarife);
    }

    @Override
    @Transactional
    public AlmoxarifeResponse alterarBloqueio(Long id, boolean bloqueado) {
        Almoxarife almoxarife = daEmpresaAtual(id);
        proibirAlteracaoDaPropriaConta(id, "Você não pode bloquear a sua própria conta.");
        if (!almoxarife.isAtivo()) {
            throw new RegraNegocioException("Não é possível alterar o acesso de um almoxarife inativo.");
        }
        almoxarife.setBloqueado(bloqueado);
        return paraResposta(repository.save(almoxarife));
    }

    static AlmoxarifeResponse paraResposta(Almoxarife almoxarife) {
        return new AlmoxarifeResponse(
                almoxarife.getId(),
                almoxarife.getNome(),
                almoxarife.getCpf(),
                almoxarife.getEmail(),
                almoxarife.getTelefone(),
                almoxarife.isAtivo(),
                almoxarife.isBloqueado(),
                almoxarife.getPerfil(),
                almoxarife.getEmpresa().getId(),
                almoxarife.getEmpresa().getNome()
        );
    }

    /** Busca sempre limitada à empresa do usuário logado: registro de outra empresa = 404. */
    private Almoxarife daEmpresaAtual(Long id) {
        return repository.findByIdAndEmpresaId(id, usuarioLogado.obter().empresaId())
                .orElseThrow(() -> new RecursoNaoEncontradoException("Almoxarife não encontrado."));
    }

    private void garantirDadosUnicos(String cpf, String email, Long idAtual) {
        boolean cpfEmUso = idAtual == null ? repository.existsByCpf(cpf) : repository.existsByCpfAndIdNot(cpf, idAtual);
        if (cpfEmUso) {
            throw new ConflitoException("Já existe um almoxarife com este CPF.");
        }
        boolean emailEmUso = idAtual == null
                ? repository.existsByEmailIgnoreCase(email)
                : repository.existsByEmailIgnoreCaseAndIdNot(email, idAtual);
        if (emailEmUso) {
            throw new ConflitoException("Já existe um almoxarife com este e-mail.");
        }
    }

    private void proibirAlteracaoDaPropriaConta(Long idAlvo, String mensagem) {
        if (Objects.equals(usuarioLogado.obter().id(), idAlvo)) {
            throw new RegraNegocioException(mensagem);
        }
    }

    private void preencher(Almoxarife destino, AlmoxarifeRequest origem, String cpf, String email) {
        destino.setNome(Normalizador.textoObrigatorio(origem.nome()));
        destino.setCpf(cpf);
        destino.setEmail(email);
        destino.setTelefone(Normalizador.textoOpcional(origem.telefone()));
    }
}

