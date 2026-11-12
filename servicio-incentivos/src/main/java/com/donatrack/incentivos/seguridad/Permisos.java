package com.donatrack.incentivos.seguridad;

/** Expresiones de {@code @PreAuthorize} que se repiten. */
public final class Permisos {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String SERVICIO = "hasRole('SERVICIO')";
    /** Un admin o el propio donante (idPersona del path). */
    public static final String ADMIN_O_DONANTE_PROPIO =
        "hasRole('ADMIN') or (hasRole('DONANTE') and @autorizacion.esPersona(#idPersona))";

    private Permisos() {
    }
}
