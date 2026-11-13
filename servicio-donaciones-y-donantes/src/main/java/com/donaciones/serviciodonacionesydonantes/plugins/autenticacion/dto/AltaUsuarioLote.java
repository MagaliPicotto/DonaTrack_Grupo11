package com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto;

import java.util.UUID;

/** Persona a la que el servicio de autenticación tiene que darle usuario (rol DONANTE o ENTIDAD_BENEFICIARIA). */
public record AltaUsuarioLote(UUID idPersona, String email, String nombre, String apellido, String rol) {
}
