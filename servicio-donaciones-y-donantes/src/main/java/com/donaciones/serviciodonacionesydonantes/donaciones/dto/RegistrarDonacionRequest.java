package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.time.LocalDate;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.bien.models.TipoBien;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegistrarDonacionRequest(
    @Schema(example = "Donación de alimentos y ropa")
    String descripcion,
    RepresentanteRequest representante,
    List<BienRequest> bienes,
    @Schema(description = "Opcional y solo para servicios internos (datos de ejemplo): fecha en que se recibió la donación. "
        + "No puede ser futura. Sin ella, la de hoy.", example = "2026-10-15")
    LocalDate fecha
) {
    /** Sin fecha: la donación se registra con la de hoy. */
    public RegistrarDonacionRequest(String descripcion, RepresentanteRequest representante, List<BienRequest> bienes) {
        this(descripcion, representante, bienes, null);
    }

    public record RepresentanteRequest(
        @Schema(example = "DNI")
        TipoDocumento tipoDocumento,
        @Schema(example = "40111222")
        String numeroDocumento
    ) {
    }

    public record BienRequest(
        @Schema(example = "PERECEDERO")
        TipoBien tipoBien,
        @Schema(example = "Leche")
        String subcategoria,
        @Schema(example = "LITRO")
        UnidadMedida unidad,
        @Schema(example = "Leche entera en tetra pack")
        String descripcion,
        @Schema(example = "20")
        Float cantidad,
        @Schema(example = "2026-12-31")
        LocalDate fechaVencimiento,
        @Schema(example = "false")
        Boolean usado
    ) {
    }
}
