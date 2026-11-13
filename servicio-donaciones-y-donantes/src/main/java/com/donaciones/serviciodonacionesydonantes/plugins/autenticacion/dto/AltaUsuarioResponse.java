package com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto;

/** Respuesta de autenticación POST /usuarios: el id del usuario creado en Keycloak. */
public record AltaUsuarioResponse(String idUsuario) {
}
