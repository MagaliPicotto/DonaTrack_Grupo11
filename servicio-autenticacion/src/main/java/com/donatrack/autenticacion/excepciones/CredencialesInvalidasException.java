package com.donatrack.autenticacion.excepciones;

/** Email o contraseña incorrectos, usuario deshabilitado o token vencido/revocado. Se traduce a 401. */
public class CredencialesInvalidasException extends RuntimeException {

    public CredencialesInvalidasException(String mensaje) {
        super(mensaje);
    }
}
