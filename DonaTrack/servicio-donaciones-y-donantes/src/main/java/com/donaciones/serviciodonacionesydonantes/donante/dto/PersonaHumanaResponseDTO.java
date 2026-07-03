package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.time.LocalDate;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;

public record PersonaHumanaResponseDTO(
    List<ContactoDto> contactos,
    DireccionDto direccion,
    DocumentoDto documento,
    String nombre,
    String apellido,
    LocalDate fechaNacimiento,
    Genero genero
) {}
