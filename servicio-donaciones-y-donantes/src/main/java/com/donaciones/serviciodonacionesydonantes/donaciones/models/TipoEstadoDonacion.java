package com.donaciones.serviciodonacionesydonantes.donaciones.models;

/** Valor de {@code donacion_independiente.estado_actual}. */
public enum TipoEstadoDonacion {
    EN_DEPOSITO,
    ASIGNADO,
    LISTO_PARA_ENTREGAR,
    EN_TRASLADO,
    ENTREGADO,
    ENTREGA_FALLIDA,
    VENCIDO
}
