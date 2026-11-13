package com.donatrack.cliente.web;

/**
 * Pantalla de inicio de cada rol. Es el destino después de iniciar sesión y del logo en cada área.
 * Roles: DONANTE, ENTIDAD, ADMIN, CHOFER (los mismos que emitirá el servicio de autenticación).
 */
public final class PanelesPorRol {

    public static final String DONANTE = "/donante";
    public static final String ENTIDAD = "/entidad";
    public static final String ADMIN = "/admin";
    public static final String CHOFER = "/chofer";

    private PanelesPorRol() {
    }

    /** Ruta del panel del rol; si el rol no se reconoce, la landing pública. */
    public static String inicio(String rol) {
        if (rol == null) {
            return "/";
        }
        return switch (rol) {
            case "DONANTE" -> DONANTE;
            case "ENTIDAD" -> ENTIDAD;
            case "ADMIN" -> ADMIN;
            case "CHOFER" -> CHOFER;
            default -> "/";
        };
    }

}
