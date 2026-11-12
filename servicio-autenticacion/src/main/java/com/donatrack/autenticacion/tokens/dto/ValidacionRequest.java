package com.donatrack.autenticacion.tokens.dto;

import jakarta.validation.constraints.NotBlank;

public record ValidacionRequest(@NotBlank String token) {
}
