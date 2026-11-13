package com.donatrack.cliente.seguridad;

/** Un servicio de DonaTrack respondió con error. {@code detalle} es el mensaje de su ProblemDetail, para mostrar. */
public class ErrorServicioException extends RuntimeException {

    private final int estado;

    public ErrorServicioException(int estado, String detalle) {
        super(detalle);
        this.estado = estado;
    }

    public int getEstado() {
        return estado;
    }

    public boolean esNoAutorizado() {
        return estado == 401;
    }
}
