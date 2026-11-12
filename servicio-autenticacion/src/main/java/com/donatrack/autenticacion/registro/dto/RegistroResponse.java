package com.donatrack.autenticacion.registro.dto;

import com.donatrack.autenticacion.usuario.dominio.Rol;

/** idUsuario es el id en Keycloak (el claim sub de sus tokens). */
public record RegistroResponse(String idUsuario, String email, Rol rol) {
}
