package com.donaciones.serviciodonacionesydonantes.autorizacion.models;

/**
 * Roles que pueden usar los endpoints. Los de usuario son los roles del realm de Keycloak; SERVICIO es otro servicio
 * de DonaTrack que llama con el token interno. REGISTRO_PENDIENTE es un usuario que entró con Google por primera vez
 * y todavía no completó sus datos: solo puede completar su registro (/registro/completar).
 */
public enum Rol {
    ADMIN,
    DONANTE,
    ENTIDAD_BENEFICIARIA,
    CHOFER,
    SERVICIO,
    REGISTRO_PENDIENTE
}
