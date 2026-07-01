package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.time.LocalDate;

public record PersonaHumanaRequestDTO(
    String nombre,
    String apellido,
    LocalDate fechaNacimiento,
    String genero
) {}
