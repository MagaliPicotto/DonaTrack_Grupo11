package com.donaciones.serviciodonacionesydonantes.donaciones.models;

/** Valor de {@code donacion_independiente.estado_actual}. */
public enum TipoEstadoDonacion {
    EN_DEPOSITO,
    ASIGNADO,
    LISTO_PARA_ENTREGAR,
    EN_TRASLADO,
    ENTREGADO,
    ENTREGA_FALLIDA,
    VENCIDO;

    public static TipoEstadoDonacion de(EstadoDonacion estado) {
        if (estado instanceof EnDeposito) {
            return EN_DEPOSITO;
        }
        if (estado instanceof Asignado) {
            return ASIGNADO;
        }
        if (estado instanceof ListoParaEntregar) {
            return LISTO_PARA_ENTREGAR;
        }
        if (estado instanceof EnTraslado) {
            return EN_TRASLADO;
        }
        if (estado instanceof Entregado) {
            return ENTREGADO;
        }
        if (estado instanceof EntregaFallida) {
            return ENTREGA_FALLIDA;
        }
        if (estado instanceof Vencido) {
            return VENCIDO;
        }
        throw new IllegalArgumentException("Estado de donación no reconocido");
    }
}
