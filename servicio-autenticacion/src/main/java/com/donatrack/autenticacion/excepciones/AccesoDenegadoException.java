package com.donatrack.autenticacion.excepciones;

/** El usuario está autenticado pero no puede hacer la operación. Se traduce a 403. */
public class AccesoDenegadoException extends RuntimeException {

    public AccesoDenegadoException(String mensaje) {
        super(mensaje);
    }
}
