package package br.com.stockflow.application.services;

import br.com.stockflow.application.exceptions.RegraNegocioException;
import br.com.stockflow.domain.validation.CpfValidador;
import java.util.Locale;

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
        if (!CpfValidador.ehValido(textoObrigatorio(cpf))) {
            throw new RegraNegocioException("Informe um CPF válido.");
        }
        return somenteDigitos(cpf);
    }

    static void exigirSenhaForte(String senha) {
        if (senha == null || senha.length() < 8) {
            throw new RegraNegocioException("A senha deve ter pelo menos 8 caracteres.");
        }
    }
}
