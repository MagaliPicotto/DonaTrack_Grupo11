package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.time.LocalDate;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;

public record RegistrarDonacionRequest(
    String descripcion,
    RepresentanteRequest representante,
    List<BienRequest> bienes
) {
    public enum TipoBien {
        PERECEDERO,
        USABLE,
        COMUN
    }

    public record RepresentanteRequest(
        String nombre,
        String apellido,
        LocalDate fechaNacimiento,
        Genero genero
    ) {
    }

    public record BienRequest(
        TipoBien tipoBien,
        String subcategoria,
        UnidadMedida unidad,
        String descripcion,
        Float cantidad,
        String rutaFoto,
        LocalDate fechaVencimiento,
        Boolean usado
    ) {
    }
}
