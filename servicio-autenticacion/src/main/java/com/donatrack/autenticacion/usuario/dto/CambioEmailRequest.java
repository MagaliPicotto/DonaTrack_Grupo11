package com.donatrack.autenticacion.usuario.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

public record CambioEmailRequest(@NotBlank @Email String email) {
}
