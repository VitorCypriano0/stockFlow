package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.EmpresaAdministradorRequest;
import br.com.stockflow.application.DTOs.EmpresaAdministradorResponse;
import br.com.stockflow.application.DTOs.StatusInstalacaoResponse;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.repository.EmpresaRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.server.ResponseStatusException;

/**
 * Bootstrap do sistema: com o banco vazio, o aplicativo JavaFX usa a chave de
 * instalação para criar a primeira empresa e o primeiro ADMIN, sem INSERT manual.
 */
@Service
public class InstalacaoService {

    private static final int TAMANHO_MINIMO_CHAVE = 32;

    private final AlmoxarifeRepository almoxarifeRepository;
    private final EmpresaRepository empresaRepository;
    private final CadastroEmpresaService cadastroEmpresa;
    private final String chaveInstalacao;

    public InstalacaoService(
            AlmoxarifeRepository almoxarifeRepository,
            EmpresaRepository empresaRepository,
            CadastroEmpresaService cadastroEmpresa,
            @Value("${APP_BOOTSTRAP_KEY:${app.bootstrap.key:}}") String chaveInstalacao
    ) {
        this.almoxarifeRepository = almoxarifeRepository;
        this.empresaRepository = empresaRepository;
        this.cadastroEmpresa = cadastroEmpresa;
        this.chaveInstalacao = chaveInstalacao == null ? "" : chaveInstalacao;
    }

    @Transactional(readOnly = true)
    public StatusInstalacaoResponse status() {
        return new StatusInstalacaoResponse(
                almoxarifeRepository.existsByRole("ROLE_ADMIN"),
                empresaRepository.count(),
                chaveConfigurada()
        );
    }

    public void validarChave(String chaveRecebida) {
        if (!chaveConfigurada()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "A instalação está desabilitada: defina APP_BOOTSTRAP_KEY (ou app.bootstrap.key) com pelo menos 32 caracteres e reinicie a API.");
        }
        byte[] esperada = chaveInstalacao.getBytes(StandardCharsets.UTF_8);
        byte[] recebida = chaveRecebida == null ? new byte[0] : chaveRecebida.getBytes(StandardCharsets.UTF_8);
        // Comparação em tempo constante para não vazar a chave por tempo de resposta.
        if (!MessageDigest.isEqual(esperada, recebida)) {
            throw new AccessDeniedException("Chave de instalação inválida.");
        }
    }

    @Transactional
    public synchronized EmpresaAdministradorResponse criarEmpresaComAdministrador(
            String chaveRecebida,
            EmpresaAdministradorRequest requisicao
    ) {
        validarChave(chaveRecebida);
        if (almoxarifeRepository.existsByRole("ROLE_ADMIN")) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "O bootstrap já foi concluído. Já existe um administrador no sistema.");
        }
        return cadastroEmpresa.abrirEmpresa(requisicao);
    }

    private boolean chaveConfigurada() {
        return chaveInstalacao.length() >= TAMANHO_MINIMO_CHAVE;
    }
}
