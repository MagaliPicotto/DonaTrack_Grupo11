package com.donaciones.serviciodonacionesydonantes.donaciones.repositories;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;

/**
 * Filtros para consultar donaciones independientes. Cada campo en null no acota.
 * fechaDesde/fechaHasta: fecha de registro de la donación.
 * entregadaDesde/entregadaHasta: fecha en que pasó a ENTREGADO (solo trae entregadas).
 * idEntidad: entidad a la que se asignó. ids: solo esas donaciones (por ejemplo, las de una entrega del mapa).
 * vencimientoDesde/vencimientoHasta: fecha de vencimiento (inclusive); sinVencimiento: true solo las que no vencen,
 * false solo las que tienen fecha de vencimiento. orden: cómo ordenar la página (null: más nuevas primero).
 */
public record FiltroDonaciones(
    UUID idDonante,
    UUID idEntidad,
    TipoEstadoDonacion estado,
    String categoria,
    String subcategoria,
    LocalDate fechaDesde,
    LocalDate fechaHasta,
    LocalDate entregadaDesde,
    LocalDate entregadaHasta,
    List<UUID> ids,
    LocalDate vencimientoDesde,
    LocalDate vencimientoHasta,
    Boolean sinVencimiento,
    OrdenListado orden
) {

    /** Sin filtros de vencimiento. */
    public FiltroDonaciones(UUID idDonante, UUID idEntidad, TipoEstadoDonacion estado, String categoria,
            String subcategoria, LocalDate fechaDesde, LocalDate fechaHasta, LocalDate entregadaDesde,
            LocalDate entregadaHasta, List<UUID> ids) {
        this(idDonante, idEntidad, estado, categoria, subcategoria, fechaDesde, fechaHasta, entregadaDesde,
            entregadaHasta, ids, null, null, null, null);
    }

    /** El mismo filtro con otro estado. */
    public FiltroDonaciones conEstado(TipoEstadoDonacion otroEstado) {
        return new FiltroDonaciones(idDonante, idEntidad, otroEstado, categoria, subcategoria, fechaDesde, fechaHasta,
            entregadaDesde, entregadaHasta, ids, vencimientoDesde, vencimientoHasta, sinVencimiento, orden);
    }

    public static FiltroDonaciones delDonante(
        UUID idDonante,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        TipoEstadoDonacion estado,
        String categoria,
        String subcategoria
    ) {
        return new FiltroDonaciones(idDonante, null, estado, categoria, subcategoria, fechaDesde, fechaHasta, null, null, null);
    }
}
