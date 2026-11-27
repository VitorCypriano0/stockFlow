package br.com.stockflow.application.services;

import br.com.stockflow.application.dto.AlmoxarifeAutenticado;
import br.com.stockflow.application.dto.AlmoxarifeResponse;
import br.com.stockflow.application.dto.EmpresaAdministradorRequest;
import br.com.stockflow.application.dto.EmpresaAdministradorResponse;
import br.com.stockflow.application.dto.LoginRequest;
import br.com.stockflow.application.dto.LoginResponse;
import br.com.stockflow.application.exceptions.CredenciaisInvalidasException;
import br.com.stockflow.application.exceptions.RecursoNaoEncontradoException;
import br.com.stockflow.application.ports.TokenJwtPort;
import br.com.stockflow.application.ports.UsuarioLogadoPort;
import br.com.stockflow.application.usecases.AutenticacaoUseCase;
import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.entities.Token;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.repository.TokenRepository;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutenticacaoService implements AutenticacaoUseCase {

    private final AlmoxarifeRepository almoxarifeRepository;
    private final TokenRepository tokenRepository;
    private final TokenJwtPort tokenJwt;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioLogadoPort usuarioLogado;
    private final CadastroEmpresaService cadastroEmpresa;

    public AutenticacaoService(
            AlmoxarifeRepository almoxarifeRepository,
            TokenRepository tokenRepository,
            TokenJwtPort tokenJwt,
            PasswordEncoder passwordEncoder,
            UsuarioLogadoPort usuarioLogado,
            CadastroEmpresaService cadastroEmpresa
    ) {
        this.almoxarifeRepository = almoxarifeRepository;
        this.tokenRepository = tokenRepository;
        this.tokenJwt = tokenJwt;
        this.passwordEncoder = passwordEncoder;
        this.usuarioLogado = usuarioLogado;
        this.cadastroEmpresa = cadastroEmpresa;
    }

    @Override
    @Transactional(readOnly = true)
    public LoginResponse entrar(LoginRequest requisicao) {
        Almoxarife almoxarife = almoxarifeRepository.findByEmailIgnoreCase(Normalizador.email(requisicao.email()))
                .filter(Almoxarife::podeAcessar)
                .filter(conta -> passwordEncoder.matches(requisicao.senha(), conta.getSenhaHash()))
                .orElseThrow(CredenciaisInvalidasException::new);

        String jwt = tokenJwt.emitir(almoxarife.getEmail());
        tokenRepository.registrar(jwt, almoxarife.getId());
        return new LoginResponse(jwt, "Bearer", tokenJwt.validadeEmMinutos());
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlmoxarifeAutenticado> validarSessao(String token) {
        Optional<String> email = tokenJwt.lerEmailSeValido(token);
        Optional<Token> sessao = tokenRepository.buscarPorValor(token);
        if (email.isEmpty() || sessao.isEmpty()) {
            return Optional.empty();
        }
        return almoxarifeRepository.findById(sessao.get().getAlmoxarifeId())
                .filter(Almoxarife::podeAcessar)
                .filter(conta -> conta.getEmail().equalsIgnoreCase(email.get()))
                .map(conta -> AlmoxarifeAutenticado.de(conta, sessao.get().getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<AlmoxarifeAutenticado> sessaoDoPrimeiroAdministrador() {
        return almoxarifeRepository.findPrimeiroAdministradorAtivo()
                .map(admin -> AlmoxarifeAutenticado.de(admin, null));
    }

    @Override
    @Transactional(readOnly = true)
    public AlmoxarifeResponse perfilDoUsuarioLogado() {
        Long id = usuarioLogado.obter().id();
        Almoxarife almoxarife = almoxarifeRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Almoxarife autenticado não encontrado."));
        return AlmoxarifeService.paraResposta(almoxarife);
    }

    @Override
    public void sair() {
        AlmoxarifeAutenticado atual = usuarioLogado.obter();
        if (atual.tokenId() != null) {
            tokenRepository.remover(atual.tokenId());
        }
    }

    @Override
    public EmpresaAdministradorResponse registrarEmpresa(EmpresaAdministradorRequest requisicao) {
        return cadastroEmpresa.abrirEmpresa(requisicao);
    }
}
