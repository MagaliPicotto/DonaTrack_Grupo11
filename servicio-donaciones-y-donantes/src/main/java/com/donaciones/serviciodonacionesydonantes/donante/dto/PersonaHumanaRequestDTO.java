package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.time.LocalDate;

import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;

public record PersonaHumanaRequestDTO(
    String nombre,
    String apellido,
    LocalDate fechaNacimiento,
    Genero genero
) {}
