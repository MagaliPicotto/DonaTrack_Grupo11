package com.donaciones.serviciodonacionesydonantes.excepciones;

/** Quien pide no tiene el rol que exige el endpoint. Se traduce a 403. */
public class SinPermisoException extends RuntimeException {

    public SinPermisoException(String mensaje) {
        super(mensaje);
    }
}
