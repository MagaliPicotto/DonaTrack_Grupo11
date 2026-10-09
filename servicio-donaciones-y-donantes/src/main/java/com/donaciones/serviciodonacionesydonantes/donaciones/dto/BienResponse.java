package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.time.LocalDate;

public record BienResponse(
    String tipoBien,
    String subcategoria,
    String unidad,
    String descripcion,
    Float cantidad,
    String rutaFoto,
    LocalDate fechaVencimiento,
    Boolean usado
) {
}
