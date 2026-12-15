package com.donaciones.serviciodonacionesydonantes.necesidad.dto.response;

import java.time.LocalDate;

import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Vista de una necesidad para la API. Los campos propios de cada tipo (situacion; tipoPeriodo y
 * periodoActual) vienen null, y no se serializan, en el otro tipo.
 * Para una recurrente, cantidadSolicitada y cantidadCubierta son las del período actual.
 * activa es false cuando la necesidad está dada de baja (fechaBaja tiene la fecha).
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record NecesidadResponse(
    UUID id,
    String tipo,
    String subcategoria,
    UnidadMedida unidadMedida,
    String descripcion,
    boolean activa,
    LocalDate fechaBaja,
    float cantidadSolicitada,
    float cantidadCubierta,
    boolean satisfecha,
    String situacion,
    TipoPeriodo tipoPeriodo,
    PeriodoResponse periodoActual,
    java.time.LocalDateTime fechaAlta
) {
    public static NecesidadResponse de(Necesidad necesidad) {
        String situacion = null;
        TipoPeriodo tipoPeriodo = null;
        PeriodoResponse periodoActual = null;
        String tipo;

        if (necesidad instanceof NecesidadRecurrente recurrente) {
            tipo = "RECURRENTE";
            tipoPeriodo = recurrente.getTipoPeriodo();
            periodoActual = PeriodoResponse.de(recurrente.getPeriodoActual());
        } else {
            tipo = "EXTRAORDINARIA";
            situacion = ((NecesidadExtraordinaria) necesidad).getSituacion();
        }

        return new NecesidadResponse(
            necesidad.getId(),
            tipo,
            necesidad.getSubcategoria().getNombre(),
            necesidad.getSubcategoria().getUnidadMedida(),
            necesidad.getDescripcion(),
            necesidad.isActiva(),
            necesidad.getFechaBaja(),
            necesidad.getCantidadSolicitada(),
            necesidad.cantidadCubierta(),
            necesidad.estaSatisfecha(),
            situacion,
            tipoPeriodo,
            periodoActual,
            necesidad.getFechaAlta()
        );
    }
}
