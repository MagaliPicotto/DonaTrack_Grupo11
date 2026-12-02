package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.util.UUID;
import java.time.LocalDate;
import java.util.List;

/**
 * Donación independiente para la API.
 * idDonacionOriginal: la donación que registró el admin (la que se modifica o da de baja en /donaciones/{id}).
 * estado: valor de TipoEstadoDonacion (EN_DEPOSITO, ASIGNADO, ...).
 * fecha: registro de la donación; fechaAsignacion: null si todavía no se asignó.
 * Los datos de la entidad vienen null si no hay asignación.
 * fotoRecepcion: nombre de la foto que cargó la entidad al recibirla (se ve en GET /fotos/{nombre}); null si no hay.
 */
public record DonacionResponse(
    UUID idDonacion,
    UUID idDonacionOriginal,
    UUID idDonante,
    String nombreDonante,
    String descripcionDonacion,
    String categoria,
    String subcategoria,
    Float cantidadTotal,
    String estado,
    LocalDate fecha,
    LocalDate fechaAsignacion,
    LocalDate fechaVencimiento,
    UUID idEntidad,
    String razonSocialEntidad,
    String organizacionCuit,
    String fotoRecepcion,
    List<BienResponse> bienes,
    /** Solo en las de ENTREGA_FALLIDA: el motivo que informó la entidad (así el listado no pide el historial de cada una). */
    String motivoEntregaFallida
) {

    /** La misma donación sin el nombre del donante (para quien no es admin ni servicio). */
    public DonacionResponse sinNombreDonante() {
        return new DonacionResponse(idDonacion, idDonacionOriginal, idDonante, null, descripcionDonacion, categoria,
            subcategoria, cantidadTotal, estado, fecha, fechaAsignacion, fechaVencimiento, idEntidad, razonSocialEntidad,
            organizacionCuit, fotoRecepcion, bienes, motivoEntregaFallida);
    }
}
