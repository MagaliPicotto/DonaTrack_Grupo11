package com.donatrack.autenticacion.tokens.dto;

import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;

/** Pedido de autorización: el token de quien llama al otro servicio y los roles que exige ese endpoint. */
public record AutorizacionRequest(
    @NotBlank String token,
    @Schema(description = "Roles permitidos (alcanza con tener uno). Vacío: solo se identifica a quien pide.",
        example = "[\"ADMIN\", \"DONANTE\"]")
    List<String> roles
) {
}
