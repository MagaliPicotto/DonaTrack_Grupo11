package com.donatrack.cliente.seguridad;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Respuesta de servicio-autenticacion a /login y /refresh. Vencimientos en segundos. */
@JsonIgnoreProperties(ignoreUnknown = true)
public record SesionAutenticacion(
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
