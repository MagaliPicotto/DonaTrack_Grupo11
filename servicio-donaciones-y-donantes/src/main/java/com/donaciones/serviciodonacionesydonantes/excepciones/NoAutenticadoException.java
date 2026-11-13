package com.donaciones.serviciodonacionesydonantes.excepciones;

/** El pedido no trae un token válido. Se traduce a 401. */
public class NoAutenticadoException extends RuntimeException {

    public NoAutenticadoException(String mensaje) {
        super(mensaje);
    }
}
