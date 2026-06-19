package com.donaciones.serviciodonacionesydonantes.dto.donanteDto;

import java.util.List;

public record DonanteResponseDTO(
    String tipoPersona,         // "HUMANA" o "JURIDICA"
    String tipoDocumento,
    String documento,
    String nombreORazonSocial,
    List<ContactoDto> contactos,
    int cantidadDonaciones
) {}