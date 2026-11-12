package com.donaciones.serviciodonacionesydonantes.seguridad;

/**
 * Roles que ve Spring Security (como autoridades ROLE_*). Los de usuario son los roles de realm de Keycloak;
 * SERVICIO lo recibe quien llama con el token interno (otro servicio de DonaTrack).
 */
public final class Roles {

    public static final String ADMIN = "ADMIN";
    public static final String DONANTE = "DONANTE";
    public static final String ENTIDAD_BENEFICIARIA = "ENTIDAD_BENEFICIARIA";
    public static final String CHOFER = "CHOFER";
    public static final String SERVICIO = "SERVICIO";

    private Roles() {
    }
}
