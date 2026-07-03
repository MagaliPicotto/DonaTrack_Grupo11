package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.util.List;

public record DonanteResponseDTO(
    String tipoPersona,         // "HUMANA" o "JURIDICA"
    String tipoDocumento,
    String documento,
    String nombreORazonSocial,
    List<ContactoDto> contactos,
    int cantidadDonaciones
) {}