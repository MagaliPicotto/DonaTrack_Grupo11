package com.donaciones.serviciodonacionesydonantes.excepciones;

/** Base de los errores por datos inválidos en la solicitud (HTTP 400). */
public class SolicitudInvalidaException extends RuntimeException {
    public SolicitudInvalidaException(String mensaje) {
        super(mensaje);
    }
}
