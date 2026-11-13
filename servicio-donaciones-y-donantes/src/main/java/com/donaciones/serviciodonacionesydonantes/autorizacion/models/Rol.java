package com.donaciones.serviciodonacionesydonantes.autorizacion.models;

/**
 * Roles que pueden usar los endpoints. Los de usuario son los roles del realm de Keycloak; SERVICIO es otro servicio
 * de DonaTrack que llama con el token interno.
 */
public enum Rol {
    ADMIN,
    DONANTE,
    ENTIDAD_BENEFICIARIA,
    CHOFER,
    SERVICIO
}
