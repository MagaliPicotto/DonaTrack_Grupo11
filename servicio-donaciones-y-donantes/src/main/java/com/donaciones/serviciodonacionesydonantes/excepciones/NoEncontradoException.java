package com.donaciones.serviciodonacionesydonantes.excepciones;

/** Base de los errores "el recurso pedido no existe" (HTTP 404). */
public class NoEncontradoException extends RuntimeException {
    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
