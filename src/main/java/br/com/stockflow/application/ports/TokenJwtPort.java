package br.com.stockflow.application.ports;

import java.util.Optional;

/** Porta para emissão e leitura de JWT (a biblioteca fica na infraestrutura). */
public interface TokenJwtPort {

    String emitir(String email);

    /** Retorna o e-mail (subject) se a assinatura e a validade estiverem corretas. */
    Optional<String> lerEmailSeValido(String token);

    long validadeEmMinutos();
}
