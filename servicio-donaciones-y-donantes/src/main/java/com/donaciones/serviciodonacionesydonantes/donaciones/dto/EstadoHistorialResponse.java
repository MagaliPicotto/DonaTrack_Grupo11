package com.donaciones.serviciodonacionesydonantes.donaciones.dto;

import java.time.LocalDateTime;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Entregado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Un cambio de estado de una donación. patenteCamion solo viene en ENTREGADO y
 * justificacion solo en ENTREGA_FALLIDA; en el resto no se serializan.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record EstadoHistorialResponse(
    String estado,
    LocalDateTime fecha,
    String patenteCamion,
    String justificacion
) {

    public static EstadoHistorialResponse de(EstadoDonacion estado) {
        return new EstadoHistorialResponse(
            TipoEstadoDonacion.de(estado).name(),
            estado.getFechaCambio(),
            estado instanceof Entregado entregado ? entregado.getCamion() : null,
            estado instanceof EntregaFallida fallida ? fallida.getJustificacion() : null
        );
    }
}
