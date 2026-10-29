package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.time.LocalDate;

import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;

import io.swagger.v3.oas.annotations.media.Schema;

public record PersonaHumanaRequestDTO(
    @Schema(example = "Ana")
    String nombre,
    @Schema(example = "Pérez")
    String apellido,
    @Schema(example = "1995-04-12")
    LocalDate fechaNacimiento,
    @Schema(example = "FEMENINO")
    Genero genero,
    @Schema(description = "Opcional, solo para representantes de una persona jurídica: si no se envía usa la dirección de la jurídica. Se ignora en una persona humana (usa personaGenerica.direccion).")
    DireccionDto direccion
) {
    public PersonaHumanaRequestDTO(String nombre, String apellido, LocalDate fechaNacimiento, Genero genero) {
        this(nombre, apellido, fechaNacimiento, genero, null);
    }
}
