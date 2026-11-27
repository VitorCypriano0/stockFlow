package br.com.stockflow.application.dto;

public record LoginResponse(String token, String tipo, long expiraEmMinutos) {
}
