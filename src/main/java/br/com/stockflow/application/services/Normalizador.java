package br.com.stockflow.application.services;

import br.com.stockflow.domain.valueobject.CPF;
import java.util.Locale;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/** Pequenas rotinas de limpeza de texto usadas pelos casos de uso. */
final class Normalizador {

    private Normalizador() {
    }

    /** Remove espaços das pontas; texto em branco vira null. */
    static String textoOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    static String textoObrigatorio(String valor) {
        return valor == null ? "" : valor.trim();
    }

    static String email(String valor) {
        return textoObrigatorio(valor).toLowerCase(Locale.ROOT);
    }

    static String somenteDigitos(String valor) {
        return valor == null ? "" : valor.replaceAll("\\D", "");
    }

    /** Valida o CPF e devolve apenas os 11 dígitos. */
    static String cpfValido(String cpf) {
        String valor = textoObrigatorio(cpf);
        if (!CPF.ehValido(valor)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Informe um CPF válido.");
        }
        return new CPF(valor).valor();
    }

    static void exigirSenhaForte(String senha) {
        if (senha == null || senha.length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A senha deve ter pelo menos 8 caracteres.");
        }
    }
}
