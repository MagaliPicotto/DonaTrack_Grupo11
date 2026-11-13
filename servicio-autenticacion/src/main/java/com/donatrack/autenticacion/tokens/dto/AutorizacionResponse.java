package com.donatrack.autenticacion.tokens.dto;

/** Quién pide, cuando está autorizado. Para el token interno: rol SERVICIO, sin id ni email. */
public record AutorizacionResponse(String idUsuario, String email, String rol) {
}
