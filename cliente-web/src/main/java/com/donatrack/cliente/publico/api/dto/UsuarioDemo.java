package com.donatrack.cliente.publico.api.dto;

import java.io.Serializable;

/** Usuario de la sesión de demostración. {@code rol}: DONANTE | ENTIDAD | ADMIN | CHOFER. Se reemplaza por Keycloak. */
public record UsuarioDemo(String email, String nombre, String rol) implements Serializable {
}
