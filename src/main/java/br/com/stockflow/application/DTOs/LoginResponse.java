package br.com.stockflow.application.DTOs;

public record LoginResponse(String token, String tipo, long expiraEmMinutos) {
}
