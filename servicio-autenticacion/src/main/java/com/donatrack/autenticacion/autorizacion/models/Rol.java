package com.donatrack.autenticacion.autorizacion.models;

/**
 * Roles que pueden usar los endpoints. Los de usuario son los roles del realm de Keycloak; SERVICIO es otro servicio
 * de DonaTrack que llama con el token interno. REGISTRO_PENDIENTE es un usuario que entró con Google por primera vez
 * y todavía no completó sus datos: no tiene rol en Keycloak y solo puede completar su registro (en donaciones).
 */
public enum Rol {
    ADMIN,
    DONANTE,
    ENTIDAD_BENEFICIARIA,
    CHOFER,
    SERVICIO,
    REGISTRO_PENDIENTE
}
