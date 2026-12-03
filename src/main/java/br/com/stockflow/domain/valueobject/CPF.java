package br.com.stockflow.domain.valueobject;

import jakarta.persistence.Embeddable;

import java.util.Objects;
import java.util.regex.Pattern;

@Embeddable
public class CPF {

    private static final Pattern FORMATO_ACEITO = Pattern.compile("[0-9.\\s-]+");
    private static final Pattern DIGITOS_REPETIDOS = Pattern.compile("([0-9])\\1{10}");

    private String cpf;

    protected CPF() {
    }

    public CPF(String cpf) {
        if (!ehValido(cpf)) {
            throw new IllegalArgumentException("Informe um CPF válido.");
        }
        this.cpf = cpf.replaceAll("\\D", "");
    }

    public static boolean ehValido(String valor) {
        if (valor == null || !FORMATO_ACEITO.matcher(valor).matches()) {
            return false;
        }

        String digitos = valor.replaceAll("\\D", "");
        if (digitos.length() != 11 || DIGITOS_REPETIDOS.matcher(digitos).matches()) {
            return false;
        }

        return calcularDigito(digitos, 9, 10) == digitos.charAt(9) - '0'
                && calcularDigito(digitos, 10, 11) == digitos.charAt(10) - '0';
    }

    private static int calcularDigito(String valor, int quantidade, int pesoInicial) {
        int soma = 0;
        for (int indice = 0; indice < quantidade; indice++) {
            soma += (valor.charAt(indice) - '0') * (pesoInicial - indice);
        }
        int digito = 11 - (soma % 11);
        return digito > 9 ? 0 : digito;
    }

    public String valor() {
        return cpf;
    }

    public String getCpf() {
        return cpf;
    }

    @Override
    public String toString() {
        return cpf.replaceAll("(\\d{3})(\\d{3})(\\d{3})(\\d{2})", "$1.$2.$3-$4");
    }

    @Override
    public boolean equals(Object objeto) {
        return this == objeto || objeto instanceof CPF outro && Objects.equals(cpf, outro.cpf);
    }

    @Override
    public int hashCode() {
        return Objects.hash(cpf);
    }
}
