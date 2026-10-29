package com.donaciones.serviciodonacionesydonantes.donaciones.models;

/**
 * Valor de {@code donacion_independiente.estado_actual}.
 * En el historial el mismo nombre lo escribe Hibernate según la subclase, sin un campo Java.
 */
public enum EstadoDonacionTipo {
    EN_DEPOSITO,
    ASIGNADO,
    LISTO_PARA_ENTREGAR,
    EN_TRASLADO,
    ENTREGADO,
    ENTREGA_FALLIDA,
    VENCIDO;

    public static EstadoDonacionTipo desde(EstadoDonacion estado) {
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

    public Class<? extends EstadoDonacion> clase() {
        return switch (this) {
            case EN_DEPOSITO -> EnDeposito.class;
            case ASIGNADO -> Asignado.class;
            case LISTO_PARA_ENTREGAR -> ListoParaEntregar.class;
            case EN_TRASLADO -> EnTraslado.class;
            case ENTREGADO -> Entregado.class;
            case ENTREGA_FALLIDA -> EntregaFallida.class;
            case VENCIDO -> Vencido.class;
        };
    }
}
