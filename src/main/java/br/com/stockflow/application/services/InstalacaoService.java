package br.com.stockflow.application.services;

import br.com.stockflow.application.dto.EmpresaAdministradorRequest;
import br.com.stockflow.application.dto.EmpresaAdministradorResponse;
import br.com.stockflow.application.dto.StatusInstalacaoResponse;
import br.com.stockflow.application.exceptions.AcessoNegadoException;
import br.com.stockflow.application.exceptions.RegraNegocioException;
import br.com.stockflow.application.usecases.InstalacaoUseCase;
import br.com.stockflow.domain.entities.Perfil;
import br.com.stockflow.domain.repository.AlmoxarifeRepository;
import br.com.stockflow.domain.repository.EmpresaRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Bootstrap do sistema: com o banco vazio, o aplicativo JavaFX usa a chave de
 * instalação para criar a primeira empresa e o primeiro ADMIN, sem INSERT manual.
 */
@Service
public class InstalacaoService implements InstalacaoUseCase {

    private static final int TAMANHO_MINIMO_CHAVE = 32;

    private final AlmoxarifeRepository almoxarifeRepository;
    private final EmpresaRepository empresaRepository;
    private final CadastroEmpresaService cadastroEmpresa;
    private final String chaveInstalacao;

    public InstalacaoService(
            AlmoxarifeRepository almoxarifeRepository,
            EmpresaRepository empresaRepository,
            CadastroEmpresaService cadastroEmpresa,
            @Value("${app.bootstrap.key:}") String chaveInstalacao
    ) {
        this.almoxarifeRepository = almoxarifeRepository;
        this.empresaRepository = empresaRepository;
        this.cadastroEmpresa = cadastroEmpresa;
        this.chaveInstalacao = chaveInstalacao == null ? "" : chaveInstalacao;
    }

    @Override
    @Transactional(readOnly = true)
    public StatusInstalacaoResponse status() {
        return new StatusInstalacaoResponse(
                almoxarifeRepository.existsByPerfil(Perfil.ADMIN),
                empresaRepository.count(),
                chaveConfigurada()
        );
    }

    @Override
    public void validarChave(String chaveRecebida) {
        if (!chaveConfigurada()) {
            throw new RegraNegocioException(
                    "A instalação está desabilitada: defina app.bootstrap.key (mínimo de 32 caracteres) e reinicie a API.");
        }
        byte[] esperada = chaveInstalacao.getBytes(StandardCharsets.UTF_8);
        byte[] recebida = chaveRecebida == null ? new byte[0] : chaveRecebida.getBytes(StandardCharsets.UTF_8);
        // Comparação em tempo constante para não vazar a chave por tempo de resposta.
        if (!MessageDigest.isEqual(esperada, recebida)) {
            throw new AcessoNegadoException("Chave de instalação inválida.");
        }
    }

    @Override
    public synchronized EmpresaAdministradorResponse criarEmpresaComAdministrador(
            String chaveRecebida,
            EmpresaAdministradorRequest requisicao
    ) {
        validarChave(chaveRecebida);
        return cadastroEmpresa.abrirEmpresa(requisicao);
    }

    private boolean chaveConfigurada() {
        return chaveInstalacao.length() >= TAMANHO_MINIMO_CHAVE;
    }
}
