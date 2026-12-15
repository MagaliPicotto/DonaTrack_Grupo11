package com.donaciones.serviciodonacionesydonantes.donaciones.graphql;

import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;

/** Tipos de entrada del esquema graphql/donaciones.graphqls. */
public final class EntradasDonacion {

    private EntradasDonacion() {
    }

    /** Input FiltroDonaciones. */
    public record Filtro(
        TipoEstadoDonacion estado,
        String categoria,
        String subcategoria,
        UUID idDonante,
        UUID idEntidad,
        List<UUID> ids,
        LocalDate registradaDesde,
        LocalDate registradaHasta,
        LocalDate entregadaDesde,
        LocalDate entregadaHasta,
        LocalDate vencimientoDesde,
        LocalDate vencimientoHasta,
        Boolean sinVencimiento
    ) {

        /** El filtro del repositorio. filtro puede ser null (sin filtros). */
        public static FiltroDonaciones aFiltro(Filtro filtro, Orden orden) {
            OrdenListado ordenListado = orden == null ? null : orden.aOrdenListado();
            if (filtro == null) {
                return new FiltroDonaciones(null, null, null, null, null, null, null, null, null, null, null, null, null,
                    ordenListado);
            }
            return new FiltroDonaciones(filtro.idDonante, filtro.idEntidad, filtro.estado, filtro.categoria,
                filtro.subcategoria, filtro.registradaDesde, filtro.registradaHasta, filtro.entregadaDesde,
                filtro.entregadaHasta, filtro.ids, filtro.vencimientoDesde, filtro.vencimientoHasta,
                filtro.sinVencimiento, ordenListado);
        }
    }

    /** Input OrdenDonaciones. */
    public record Orden(CampoOrden campo, Direccion direccion) {

        OrdenListado aOrdenListado() {
            // Los nombres son los campos que acepta el listado de donaciones (JpaDonacionIndependienteRepository).
            return new OrdenListado(campo.name().toLowerCase(Locale.ROOT), direccion != Direccion.ASC);
        }
    }

    public enum CampoOrden {
        FECHA, DESCRIPCION, CATEGORIA, VENCIMIENTO, ESTADO
    }

    public enum Direccion {
        ASC, DESC
    }
}
