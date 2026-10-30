package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.util.List;
import java.util.UUID;

/**
 * Datos de la persona de un donante (humana o jurídica). Lo consume servicio-incentivos.
 * Según {@code tipoPersona} vienen nombre/apellido (HUMANA) o razonSocial (JURIDICA); el resto queda en null.
 */
public record PersonaDonanteResponseDTO(
    UUID idPersona,
    String tipoPersona,
    String nombre,
    String apellido,
    String razonSocial,
    DocumentoDto documento,
    List<ContactoDto> contactos
) {}
