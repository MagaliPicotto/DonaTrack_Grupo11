package com.donaciones.serviciodonacionesydonantes.donante.dto;

import java.util.List;

public record PersonaDto(
    List<ContactoDto> contactos,
    DireccionDto direccion,
    DocumentoDto documento
) {}
