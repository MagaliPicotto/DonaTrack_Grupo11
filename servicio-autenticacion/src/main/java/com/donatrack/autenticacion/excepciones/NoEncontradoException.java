package com.donatrack.autenticacion.excepciones;

/** El recurso pedido no existe. Se traduce a 404. */
public class NoEncontradoException extends RuntimeException {

    public NoEncontradoException(String mensaje) {
        super(mensaje);
    }
}
