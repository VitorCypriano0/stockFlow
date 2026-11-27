package br.com.stockflow.application.exceptions;

public class NcmNaoEncontradoException extends RuntimeException {

    public NcmNaoEncontradoException(String codigo) {
        super("O NCM " + codigo + " não consta na tabela oficial. Confira os 8 dígitos ou pesquise pela descrição.");
    }
}
