package com.broker.broker.excepciones;

/** Otro servicio de DonaTrack (autenticación, donaciones) no respondió. Se traduce a 502. */
public class ServicioExternoException extends RuntimeException {

    public ServicioExternoException(String mensaje, Throwable causa) {
        super(mensaje, causa);
    }
}
