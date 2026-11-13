package com.donatrack.autenticacion.excepciones;

/** El pedido choca con algo que ya existe (por ejemplo, un email ya registrado). Se traduce a 409. */
public class ConflictoException extends RuntimeException {

    public ConflictoException(String mensaje) {
        super(mensaje);
    }
}
