package com.donatrack.cliente.web;

/**
 * Pantalla de inicio de cada rol. Es el destino después de iniciar sesión y del logo en cada área.
 * Roles: los de autenticación (DONANTE, ENTIDAD_BENEFICIARIA, ADMIN, CHOFER); ENTIDAD se acepta como alias.
 */
public final class PanelesPorRol {

    public static final String DONANTE = "/donante";
    public static final String ENTIDAD = "/entidad";
    public static final String ADMIN = "/admin";
    public static final String CHOFER = "/chofer";
    /** Quien entró con Google por primera vez: elige si es donante o entidad y completa sus datos. */
    public static final String COMPLETAR_REGISTRO = "/registro/completar";

    private PanelesPorRol() {
    }

    /** Ruta del panel del rol; si el rol no se reconoce, la landing pública. */
    public static String inicio(String rol) {
        if (rol == null) {
            return "/";
        }
        return switch (rol) {
            case "DONANTE" -> DONANTE;
            case "ENTIDAD", "ENTIDAD_BENEFICIARIA" -> ENTIDAD;
            case "ADMIN" -> ADMIN;
            case "CHOFER" -> CHOFER;
            case "REGISTRO_PENDIENTE" -> COMPLETAR_REGISTRO;
            default -> "/";
        };
    }

}
