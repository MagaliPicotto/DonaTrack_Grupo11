package com.donatrack.autenticacion.usuario.dto;

import java.util.UUID;

/**
 * Resultado por persona. Si salió bien, idUsuario es su usuario (creado = false si ya existía uno con ese email);
 * si no, idUsuario es null y error dice por qué.
 */
public record ResultadoAltaLote(UUID idPersona, String idUsuario, boolean creado, String error) {
}
