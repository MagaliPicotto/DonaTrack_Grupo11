package com.donatrack.autenticacion.keycloak.client.dto;

/** Tokens que entrega Keycloak al hacer login o refresh. Los vencimientos están en segundos. */
public record TokensKeycloak(String accessToken, String refreshToken, long expiraEn, long refreshExpiraEn) {
}
