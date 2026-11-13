package com.donatrack.autenticacion.usuario.dto;

import com.donatrack.autenticacion.usuario.dominio.Rol;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Usuario para una persona que da de alta el servicio de donaciones. Con {@code contrasena}: la eligió la persona al
 * registrarse. Sin ella: alta por una persona administradora, se genera una temporal y le llega por mail.
 */
public record AltaUsuarioRequest(
    @Schema(example = "ana.perez@example.com") @NotBlank @Email String email,
    @Schema(example = "Ana") String nombre,
    @Schema(example = "Pérez") String apellido,
    @Schema(example = "DONANTE", allowableValues = {"DONANTE", "ENTIDAD_BENEFICIARIA"}) @NotNull Rol rol,
    @Schema(example = "UnaClaveSegura1", description = "Vacía: se genera una temporal y se manda por mail.")
    @Size(min = 8, message = "debe tener al menos 8 caracteres") String contrasena
) {
}
