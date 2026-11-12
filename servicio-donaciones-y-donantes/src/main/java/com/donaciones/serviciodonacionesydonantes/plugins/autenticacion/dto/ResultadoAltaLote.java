package com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto;

import java.util.UUID;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/** Usuario dado (idUsuario) o motivo por el que no se pudo (error). */
@JsonIgnoreProperties(ignoreUnknown = true)
public record ResultadoAltaLote(UUID idPersona, String idUsuario, boolean creado, String error) {
}
