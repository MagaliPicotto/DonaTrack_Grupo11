package com.donatrack.autenticacion.sesion.dto;

import jakarta.validation.constraints.NotBlank;

/** Vuelta de Google: el código de un solo uso y la dirección de vuelta que se usó para ir (tiene que ser la misma). */
public record LoginGoogleRequest(@NotBlank String codigo, @NotBlank String redirectUri) {
}
