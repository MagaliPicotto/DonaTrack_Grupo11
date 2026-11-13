package com.donaciones.serviciodonacionesydonantes.registro.dto;

import java.util.UUID;

/** Id del donante o de la entidad que se registró. Ya puede iniciar sesión con su email y contraseña. */
public record RegistroResponse(UUID id) {
}
