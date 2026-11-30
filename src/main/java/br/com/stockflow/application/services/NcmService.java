package br.com.stockflow.application.services;

import br.com.stockflow.application.DTOs.NcmResponse;
import br.com.stockflow.domain.interfaces.ConsultaNcmPort;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Caso de uso da classificação fiscal: valida a entrada e delega à porta externa. */
@Service
public class NcmService {

    private static final int LIMITE_RESULTADOS = 15;

    private final ConsultaNcmPort consultaNcm;

    public NcmService(ConsultaNcmPort consultaNcm) {
        this.consultaNcm = consultaNcm;
    }

    public NcmResponse consultar(String codigo) {
        String digitos = exigirOitoDigitos(codigo);
        return consultaNcm.buscarPorCodigo(digitos)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "O NCM " + formatar(digitos) + " não consta na tabela oficial. Confira os 8 dígitos ou pesquise pela descrição."));
    }

    public List<NcmResponse> pesquisar(String termo) {
        String texto = Normalizador.textoObrigatorio(termo);
        if (texto.length() < 3) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Digite pelo menos 3 letras para pesquisar o NCM.");
        }
        return consultaNcm.pesquisarPorTermo(texto).stream()
                // A tabela traz capítulos e posições; só os códigos completos servem para o item.
                .filter(ncm -> Normalizador.somenteDigitos(ncm.codigo()).length() == 8)
                .limit(LIMITE_RESULTADOS)
                .toList();
    }

    static String exigirOitoDigitos(String codigo) {
        String digitos = Normalizador.somenteDigitos(codigo);
        if (digitos.length() != 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "O NCM deve ter 8 dígitos (ex.: 8471.30.12).");
        }
        return digitos;
    }

    static String formatar(String digitos) {
        return digitos.substring(0, 4) + "." + digitos.substring(4, 6) + "." + digitos.substring(6);
    }
}
