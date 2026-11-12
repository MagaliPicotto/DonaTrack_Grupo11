package com.donatrack.autenticacion.sesion.dto;

/**
 * Tokens de la sesión y datos para que el front decida a dónde llevar al usuario. Si debeCambiarContrasena es true,
 * el front tiene que pedirle una contraseña nueva antes de dejarlo seguir. Vencimientos en segundos.
 */
public record SesionResponse(
    String accessToken,
    String refreshToken,
    long expiraEn,
    long refreshExpiraEn,
    String idUsuario,
    String email,
    String rol,
    boolean debeCambiarContrasena
) {
}
