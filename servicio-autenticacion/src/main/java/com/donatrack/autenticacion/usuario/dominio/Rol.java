package com.donatrack.autenticacion.usuario.dominio;

/** Roles del realm de Keycloak (los mismos nombres que en keycloak/donatrack-realm.json). */
public enum Rol {
    DONANTE,
    ENTIDAD_BENEFICIARIA,
    ADMIN;

    /** Roles con los que una persona puede registrarse sola (R3). Los ADMIN se crean con el ABML de admins. */
    public boolean permiteRegistro() {
        return this == DONANTE || this == ENTIDAD_BENEFICIARIA;
    }
}
