package com.donatrack.incentivos.excepciones;

/** Otro servicio (autenticación) falló o no respondió. Se traduce a 502. */
public class ServicioExternoException extends RuntimeException {

    public ServicioExternoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
