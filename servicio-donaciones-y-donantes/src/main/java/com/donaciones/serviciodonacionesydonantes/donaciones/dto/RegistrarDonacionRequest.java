package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.time.LocalDate;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;

import io.swagger.v3.oas.annotations.media.Schema;

public record RegistrarDonacionRequest(
    @Schema(example = "Donación de alimentos y ropa")
    String descripcion,
    RepresentanteRequest representante,
    List<BienRequest> bienes
) {
    @Schema(example = "PERECEDERO")
    public enum TipoBien {
        PERECEDERO,
        USABLE,
        COMUN
    }

    public record RepresentanteRequest(
        @Schema(example = "Luis")
        String nombre,
        @Schema(example = "Gómez")
        String apellido,
        @Schema(example = "1980-09-03")
        LocalDate fechaNacimiento,
        @Schema(example = "MASCULINO")
        Genero genero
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
        @Schema(example = "https://ejemplo.com/leche.jpg")
        String rutaFoto,
        @Schema(example = "2026-12-31")
        LocalDate fechaVencimiento,
        @Schema(example = "false")
        Boolean usado
    ) {
    }
}
