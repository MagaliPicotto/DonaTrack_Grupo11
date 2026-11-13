package com.donatrack.autenticacion.keycloak.client.dto;

/**
 * Datos para crear un usuario en Keycloak. {@code debeCambiarContrasena} marca que la contraseña es temporal
 * (generada por el sistema) y se debe cambiar en el primer ingreso.
 */
public record NuevoUsuario(String email, String nombre, String apellido, String contrasena, boolean debeCambiarContrasena) {

    public NuevoUsuario(String email, String nombre, String apellido, String contrasena) {
        this(email, nombre, apellido, contrasena, false);
    }
}
