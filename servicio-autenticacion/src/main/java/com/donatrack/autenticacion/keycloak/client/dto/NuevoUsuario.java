package com.donatrack.autenticacion.keycloak.client.dto;

/** Datos para crear un usuario en Keycloak. */
public record NuevoUsuario(String email, String nombre, String apellido, String contrasena) {
}
