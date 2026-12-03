package com.donaciones.serviciodonacionesydonantes.donaciones.graphql;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.BienResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.dto.DonacionResponse;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;

/** Tipos de salida del esquema graphql/donaciones.graphqls. */
public final class NodosDonacion {

    private NodosDonacion() {
    }

    /**
     * Tipo Donacion. asignacion e historial no están acá: se resuelven en lote y solo si la query los pide.
     * conDetalle (no está en el esquema): quien consulta puede ver el nombre del donante y el historial.
     */
    public record Donacion(
        UUID id,
        UUID idDonacionOriginal,
        String descripcion,
        String categoria,
        String subcategoria,
        Float cantidadTotal,
        TipoEstadoDonacion estado,
        LocalDate fecha,
        LocalDate fechaVencimiento,
        String fotoRecepcion,
        String motivoEntregaFallida,
        List<BienResponse> bienes,
        DonanteResumen donante,
        boolean conDetalle
    ) {

        /** De la respuesta REST armada sin asignación (DonacionResponseMapper#sinAsignacion). */
        public static Donacion de(DonacionResponse r, boolean conDetalle) {
            DonanteResumen donante = r.idDonante() == null ? null
                : new DonanteResumen(r.idDonante(), conDetalle ? r.nombreDonante() : null);
            return new Donacion(r.idDonacion(), r.idDonacionOriginal(), r.descripcionDonacion(), r.categoria(),
                r.subcategoria(), r.cantidadTotal(), r.estado() == null ? null : TipoEstadoDonacion.valueOf(r.estado()),
                r.fecha(), r.fechaVencimiento(), r.fotoRecepcion(), r.motivoEntregaFallida(), r.bienes(), donante,
                conDetalle);
        }
    }

    public record DonanteResumen(UUID id, String nombre) {
    }

    public record AsignacionNodo(LocalDate fecha, EntidadResumen entidad) {

        /** null si no hay asignación. */
        public static AsignacionNodo de(Asignacion asignacion) {
            if (asignacion == null || asignacion.getEntidad() == null) {
                return null;
            }
            EntidadBeneficiaria entidad = asignacion.getEntidad();
            return new AsignacionNodo(
                asignacion.getFecha() == null ? null : asignacion.getFecha().toLocalDate(),
                new EntidadResumen(entidad.getId(), entidad.getPersonaJuridica().getRazonSocial(),
                    entidad.getPersonaJuridica().getDocumento().getDetalle()));
        }
    }

    public record EntidadResumen(UUID id, String razonSocial, String cuit) {
    }

    /** totalElementos y totalPaginas quedan null si la query no los pidió (no se cuenta). */
    public record PaginaDonaciones(List<Donacion> contenido, int pagina, int tamanio, Long totalElementos,
                                   Integer totalPaginas) {
    }
}
