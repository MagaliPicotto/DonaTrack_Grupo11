package com.donatrack.cliente.seguridad;

/** El token del usuario ya no sirve (venció el refresh o se cerró la sesión): hay que volver a iniciar sesión. */
public class SesionVencidaException extends RuntimeException {

    public SesionVencidaException(String mensaje) {
        super(mensaje);
    }
}
