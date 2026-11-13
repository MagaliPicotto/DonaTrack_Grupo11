package com.donatrack.incentivos.autenticacion.client.dto;

import com.donatrack.incentivos.autorizacion.dominio.Rol;

/**
 * Respuesta de autenticación POST /tokens/autorizacion cuando el pedido está autorizado: quién pide. Para otro
 * servicio que llamó con el token interno: rol SERVICIO, sin id ni email.
 */
public record AutorizacionResponse(String idUsuario, String email, Rol rol) {
}
