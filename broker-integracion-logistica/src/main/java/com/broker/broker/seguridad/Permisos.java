package com.broker.broker.seguridad;

/** Expresiones de {@code @PreAuthorize} que se repiten. */
public final class Permisos {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String SERVICIO = "hasRole('SERVICIO')";
    public static final String ADMIN_O_SERVICIO = "hasAnyRole('ADMIN','SERVICIO')";
    public static final String ADMIN_O_CHOFER = "hasAnyRole('ADMIN','CHOFER')";

    private Permisos() {
    }
}
