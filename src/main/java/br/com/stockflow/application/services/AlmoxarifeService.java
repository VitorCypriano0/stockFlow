package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.AlmoxarifeAutenticado;
import br.com.stockflow.application.DTOs.AlmoxarifeRequest;
import br.com.stockflow.application.DTOs.AlmoxarifeResponse;
import br.com.stockflow.application.DTOs.BootstrapRequest;
import br.com.stockflow.application.DTOs.BootstrapResponse;
import br.com.stockflow.application.DTOs.EmpresaAdministradorRequest;
import br.com.stockflow.application.DTOs.EmpresaAdministradorResponse;
import br.com.stockflow.domain.domainServices.AlmoxarifeDomainService;
import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Empresa;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.repository.EmpresaRepository;
import br.com.stockflow.domain.valueobject.CPF;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Objects;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Gestão de usuários e acesso ao usuário autenticado. */
@Service
public class AlmoxarifeService {

    private static final int TAMANHO_MINIMO_CHAVE_BOOTSTRAP = 32;

    @Autowired
    private AlmoxarifeRepository repository;

    @Autowired
    private EmpresaRepository empresaRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private AlmoxarifeDomainService almoxarifeDomainService;

    @Autowired
    private CadastroEmpresaService cadastroEmpresaService;

    @Value("${APP_BOOTSTRAP_KEY:${app.bootstrap.key:}}")
    private String chaveBootstrap;

    public AlmoxarifeAutenticado getAlmoxarifeLogado() {
        return (AlmoxarifeAutenticado) SecurityContextHolder.getContext()
                .getAuthentication()
                .getPrincipal();
    }

    @Transactional(readOnly = true)
    public Empresa getEmpresaUsuarioLogado() {
        Long empresaId = getAlmoxarifeLogado().empresaId();
        return empresaId == null ? null : empresaRepository.getReferenceById(empresaId);
    }

    @Transactional(readOnly = true)
    public List<AlmoxarifeResponse> listar() {
        return repository.findAllByEmpresa_IdOrderByNomeAsc(getAlmoxarifeLogado().empresaId()).stream()
                .map(AlmoxarifeService::paraResposta)
                .toList();
    }

    @Transactional(readOnly = true)
    public AlmoxarifeResponse buscar(Long id) {
        return paraResposta(daEmpresaAtual(id));
    }

    @Transactional
    public AlmoxarifeResponse criar(AlmoxarifeRequest requisicao) {
        AlmoxarifeAutenticado atual = getAlmoxarifeLogado();
        Empresa empresa = empresaRepository.findById(atual.empresaId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Empresa não encontrada."));
        CPF cpf = Normalizador.cpfValido(requisicao.cpf());
        String email = Normalizador.email(requisicao.email());
        Normalizador.exigirSenhaForte(requisicao.senha());
        almoxarifeDomainService.validarUnicidade(null, email, cpf);

        String role = requisicao.role() == null ? "ROLE_USER" : requisicao.role();
        Almoxarife novo = new Almoxarife(
                Normalizador.textoObrigatorio(requisicao.nome()),
                cpf,
                email,
                Normalizador.textoOpcional(requisicao.telefone()),
                passwordEncoder.encode(requisicao.senha()),
                role,
                empresa
        );
        return paraResposta(repository.save(novo));
    }

    @Transactional
    public AlmoxarifeResponse atualizar(Long id, AlmoxarifeRequest requisicao) {
        Almoxarife almoxarife = daEmpresaAtual(id);
        CPF cpf = Normalizador.cpfValido(requisicao.cpf());
        String email = Normalizador.email(requisicao.email());
        almoxarifeDomainService.validarUnicidade(id, email, cpf);

        if (requisicao.role() != null) {
            almoxarife.alterarRole(requisicao.role(), Objects.equals(getAlmoxarifeLogado().id(), id));
        }
        almoxarife.atualizarCadastro(
                Normalizador.textoObrigatorio(requisicao.nome()),
                cpf,
                email,
                Normalizador.textoOpcional(requisicao.telefone())
        );
        if (requisicao.senha() != null && !requisicao.senha().isBlank()) {
            Normalizador.exigirSenhaForte(requisicao.senha());
            almoxarife.setSenhaHash(passwordEncoder.encode(requisicao.senha()));
        }
        return paraResposta(repository.save(almoxarife));
    }

    @Transactional
    public void desativar(Long id) {
        Almoxarife almoxarife = daEmpresaAtual(id);
        almoxarife.desativar(Objects.equals(getAlmoxarifeLogado().id(), id));
        repository.save(almoxarife);
    }

    @Transactional
    public AlmoxarifeResponse alterarBloqueio(Long id, boolean bloqueado) {
        Almoxarife almoxarife = daEmpresaAtual(id);
        almoxarife.alterarBloqueio(bloqueado, Objects.equals(getAlmoxarifeLogado().id(), id));
        return paraResposta(repository.save(almoxarife));
    }

    @Transactional
    public synchronized BootstrapResponse criarPrimeiroAdministradorDesktop(
            String chaveRecebida,
            BootstrapRequest requisicao
    ) {
        validarChaveBootstrap(chaveRecebida);
        almoxarifeDomainService.validarPrimeiroAdministrador();

        EmpresaAdministradorResponse criado = cadastroEmpresaService.abrirEmpresa(
                new EmpresaAdministradorRequest(
                        requisicao.empresaNome(),
                        requisicao.nome(),
                        requisicao.cpf(),
                        requisicao.email(),
                        requisicao.telefone(),
                        requisicao.senha()
                )
        );
        return new BootstrapResponse(
                criado.empresaId(),
                criado.empresaNome(),
                criado.administradorId(),
                criado.administradorNome(),
                criado.administradorEmail()
        );
    }

    static AlmoxarifeResponse paraResposta(Almoxarife almoxarife) {
        return new AlmoxarifeResponse(
                almoxarife.getId(),
                almoxarife.getNome(),
                almoxarife.getCpf().valor(),
                almoxarife.getEmail(),
                almoxarife.getTelefone(),
                almoxarife.isAtivo(),
                almoxarife.isBloqueado(),
                almoxarife.getRole(),
                almoxarife.getEmpresa().getId(),
                almoxarife.getEmpresa().getNome()
        );
    }

    private Almoxarife daEmpresaAtual(Long id) {
        Long empresaId = getAlmoxarifeLogado().empresaId();
        return repository.findByIdAndEmpresa_Id(id, empresaId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Almoxarife não encontrado."));
    }

    private void validarChaveBootstrap(String chaveRecebida) {
        if (chaveBootstrap == null || chaveBootstrap.length() < TAMANHO_MINIMO_CHAVE_BOOTSTRAP) {
            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "O cadastro inicial está desabilitado. Configure a chave de instalação."
            );
        }
        byte[] esperada = chaveBootstrap.getBytes(StandardCharsets.UTF_8);
        byte[] recebida = chaveRecebida == null ? new byte[0] : chaveRecebida.getBytes(StandardCharsets.UTF_8);
        if (!MessageDigest.isEqual(esperada, recebida)) {
            throw new AccessDeniedException("Chave de instalação inválida.");
        }
    }
}
