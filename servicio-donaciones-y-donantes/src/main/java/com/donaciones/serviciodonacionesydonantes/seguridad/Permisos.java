package com.donaciones.serviciodonacionesydonantes.seguridad;

/**
 * Expresiones de {@code @PreAuthorize} que se repiten. Los chequeos de propiedad usan el bean {@link Autorizacion}
 * y se escriben en cada endpoint porque dependen del nombre de su parámetro.
 */
public final class Permisos {

    public static final String ADMIN = "hasRole('ADMIN')";
    public static final String SERVICIO = "hasRole('SERVICIO')";
    public static final String ADMIN_O_SERVICIO = "hasAnyRole('ADMIN','SERVICIO')";

    private Permisos() {
    }
}
