package com.donatrack.autenticacion.registro.dto;

import java.util.UUID;

import com.donatrack.autenticacion.usuario.dominio.Rol;

/**
 * idUsuario es el id en Keycloak (el claim sub de sus tokens). idPersona es el del donante (null para una entidad)
 * e idEntidad el de la entidad beneficiaria (null para un donante).
 */
public record RegistroResponse(String idUsuario, String email, Rol rol, UUID idPersona, UUID idEntidad) {
}
