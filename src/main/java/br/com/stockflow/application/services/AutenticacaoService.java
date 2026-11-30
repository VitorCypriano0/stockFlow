package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.AlmoxarifeAutenticado;
import br.com.stockflow.application.DTOs.AlmoxarifeResponse;
import br.com.stockflow.application.DTOs.EmpresaAdministradorRequest;
import br.com.stockflow.application.DTOs.EmpresaAdministradorResponse;
import br.com.stockflow.application.DTOs.LoginRequest;
import br.com.stockflow.application.DTOs.LoginResponse;
import br.com.stockflow.domain.interfaces.UsuarioLogadoPort;
import br.com.stockflow.domain.entities.Almoxarife;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import com.auth0.jwt.exceptions.JWTVerificationException;
import java.util.Optional;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AutenticacaoService {

    private final AlmoxarifeRepository almoxarifeRepository;
    private final TokenService tokenService;
    private final PasswordEncoder passwordEncoder;
    private final UsuarioLogadoPort usuarioLogado;
    private final CadastroEmpresaService cadastroEmpresa;

    public AutenticacaoService(
            AlmoxarifeRepository almoxarifeRepository,
            TokenService tokenService,
            PasswordEncoder passwordEncoder,
            UsuarioLogadoPort usuarioLogado,
            CadastroEmpresaService cadastroEmpresa
    ) {
        this.almoxarifeRepository = almoxarifeRepository;
        this.tokenService = tokenService;
        this.passwordEncoder = passwordEncoder;
        this.usuarioLogado = usuarioLogado;
        this.cadastroEmpresa = cadastroEmpresa;
    }

    @Transactional
    public LoginResponse entrar(LoginRequest requisicao) {
        Almoxarife almoxarife = almoxarifeRepository.findByEmailIgnoreCase(Normalizador.email(requisicao.email()))
                .filter(Almoxarife::podeAcessar)
                .filter(conta -> passwordEncoder.matches(requisicao.senha(), conta.getSenhaHash()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Credenciais inválidas."));

        String jwt = tokenService.gerarToken(almoxarife.getEmail());
        return new LoginResponse(jwt, "Bearer", tokenService.validadeEmMinutos());
    }

    @Transactional(readOnly = true)
    public Optional<AlmoxarifeAutenticado> validarSessao(String token) {
        try {
            return Optional.of(tokenService.verificarToken(token));
        } catch (JWTVerificationException erro) {
            return Optional.empty();
        }
    }

    @Transactional(readOnly = true)
    public Optional<AlmoxarifeAutenticado> sessaoDoPrimeiroAdministrador() {
        return almoxarifeRepository.findFirstByRoleAndAtivoTrueOrderByIdAsc("ROLE_ADMIN")
                .map(admin -> AlmoxarifeAutenticado.de(admin, null));
    }

    @Transactional(readOnly = true)
    public AlmoxarifeResponse perfilDoUsuarioLogado() {
        Long id = usuarioLogado.obter().id();
        Almoxarife almoxarife = almoxarifeRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Almoxarife autenticado não encontrado."));
        return AlmoxarifeService.paraResposta(almoxarife);
    }

    public void sair() {
        AlmoxarifeAutenticado atual = usuarioLogado.obter();
        if (atual.tokenId() != null) {
            tokenService.revogar(atual.tokenId());
        }
    }

    public EmpresaAdministradorResponse registrarEmpresa(EmpresaAdministradorRequest requisicao) {
        return cadastroEmpresa.abrirEmpresa(requisicao);
    }
}
