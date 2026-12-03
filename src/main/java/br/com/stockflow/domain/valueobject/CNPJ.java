package br.com.stockflow.domain.valueobject;

import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.regex.Pattern;

@Embeddable
public class CNPJ {

    private static final Pattern FORMATO_ACEITO = Pattern.compile("[0-9./\\s-]+");
    private static final Pattern DIGITOS_REPETIDOS = Pattern.compile("([0-9])\\1{13}");
    private static final int[] PESOS_PRIMEIRO_DIGITO = {5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};
    private static final int[] PESOS_SEGUNDO_DIGITO = {6, 5, 4, 3, 2, 9, 8, 7, 6, 5, 4, 3, 2};

    private String cnpj;

    protected CNPJ() {
    }

    public CNPJ(String cnpj) {
        if (!ehValido(cnpj)) {
            throw new IllegalArgumentException("Informe um CNPJ válido.");
        }
        this.cnpj = cnpj.replaceAll("\\D", "");
    }

    public static boolean ehValido(String valor) {
        if (valor == null || !FORMATO_ACEITO.matcher(valor).matches()) {
            return false;
        }

        String digitos = valor.replaceAll("\\D", "");
        if (digitos.length() != 14 || DIGITOS_REPETIDOS.matcher(digitos).matches()) {
            return false;
        }

        return calcularDigito(digitos, 12, PESOS_PRIMEIRO_DIGITO) == digitos.charAt(12) - '0'
                && calcularDigito(digitos, 13, PESOS_SEGUNDO_DIGITO) == digitos.charAt(13) - '0';
    }

    private static int calcularDigito(String valor, int quantidade, int[] pesos) {
        int soma = 0;
        for (int indice = 0; indice < quantidade; indice++) {
            soma += (valor.charAt(indice) - '0') * pesos[indice];
        }
        int digito = 11 - (soma % 11);
        return digito > 9 ? 0 : digito;
    }

    public String valor() {
        return cnpj;
    }

    public String getCnpj() {
        return cnpj;
    }

    @Override
    public String toString() {
        return cnpj.replaceAll("(\\d{2})(\\d{3})(\\d{3})(\\d{4})(\\d{2})", "$1.$2.$3/$4-$5");
    }

    @Override
    public boolean equals(Object objeto) {
        return this == objeto || objeto instanceof CNPJ outro && Objects.equals(cnpj, outro.cnpj);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cnpj);
    }
}
