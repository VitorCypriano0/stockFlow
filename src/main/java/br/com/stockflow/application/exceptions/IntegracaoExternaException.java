package br.com.stockflow.application.exceptions;

/** Falha de comunicação com um serviço de terceiros (timeout, erro 5xx, resposta ilegível). */
public class IntegracaoExternaException extends RuntimeException {

    public IntegracaoExternaException(String mensagem, Throwable causa) {
        super(mensagem, causa);
    }
}
