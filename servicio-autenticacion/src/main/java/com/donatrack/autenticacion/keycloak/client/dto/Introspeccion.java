package com.donatrack.autenticacion.keycloak.client.dto;

import java.util.List;

/** Resultado de la introspección de un token en Keycloak. Si no está activo, el resto de los campos viene vacío. */
public record Introspeccion(boolean activo, String idUsuario, String email, List<String> roles) {

    public static Introspeccion inactivo() {
        return new Introspeccion(false, null, null, List.of());
    }
}
