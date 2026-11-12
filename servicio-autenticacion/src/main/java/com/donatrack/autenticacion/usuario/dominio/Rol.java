package com.donatrack.autenticacion.usuario.dominio;

import java.util.Collection;
import java.util.Optional;

/** Roles del realm de Keycloak (los mismos nombres que en keycloak/donatrack-realm.json). */
public enum Rol {
    DONANTE,
    ENTIDAD_BENEFICIARIA,
    ADMIN,
    CHOFER;

    /** Roles con los que una persona puede registrarse sola (R3). ADMIN y CHOFER los da de alta un admin. */
    public boolean permiteRegistro() {
        return this == DONANTE || this == ENTIDAD_BENEFICIARIA;
    }

    /** Rol de DonaTrack entre los roles de realm de un usuario (Keycloak agrega roles propios, que se ignoran). */
    public static Optional<Rol> entre(Collection<String> rolesDeRealm) {
        if (rolesDeRealm == null) {
            return Optional.empty();
        }
        for (Rol rol : values()) {
            if (rolesDeRealm.contains(rol.name())) {
                return Optional.of(rol);
            }
        }
        return Optional.empty();
    }
}
