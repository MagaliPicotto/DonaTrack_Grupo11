package com.donaciones.serviciodonacionesydonantes.excepciones;

/** Base de los errores por estado incompatible con la operación (HTTP 409). */
public class ConflictoException extends RuntimeException {
    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
