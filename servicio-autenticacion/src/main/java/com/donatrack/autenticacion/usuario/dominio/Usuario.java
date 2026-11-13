package com.donatrack.autenticacion.usuario.dominio;

import java.time.LocalDate;

/**
 * Usuario de DonaTrack. No se persiste en este servicio: lo guarda Keycloak y el cliente de Keycloak lo arma
 * a partir de su representación. La contraseña nunca sale de Keycloak.
 */
public class Usuario {

    private final String id;
    private final String email;
    private final String nombre;
    private final String apellido;
    private final Rol rol;
    private final boolean habilitado;
    private final LocalDate fechaAlta;
    private final boolean debeCambiarContrasena;

    public Usuario(String id, String email, String nombre, String apellido, Rol rol, boolean habilitado,
            LocalDate fechaAlta) {
        this(id, email, nombre, apellido, rol, habilitado, fechaAlta, false);
    }

    public Usuario(String id, String email, String nombre, String apellido, Rol rol, boolean habilitado,
            LocalDate fechaAlta, boolean debeCambiarContrasena) {
        this.debeCambiarContrasena = debeCambiarContrasena;
        this.id = id;
        this.email = email;
        this.nombre = nombre;
        this.apellido = apellido;
        this.rol = rol;
        this.habilitado = habilitado;
        this.fechaAlta = fechaAlta;
    }

    /** Activo = puede iniciar sesión. Dar de baja a un usuario lo deshabilita en Keycloak. */
    public boolean estaActivo() {
        return this.habilitado;
    }

    public boolean esAdmin() {
        return this.rol == Rol.ADMIN;
    }

    public boolean tieneRol(Rol rol) {
        return this.rol == rol;
    }

    /** Se le dio una contraseña temporal (alta por admin, CSV o recuperación) y todavía no la cambió. */
    public boolean debeCambiarContrasena() {
        return this.debeCambiarContrasena;
    }

    public String getId() {
        return this.id;
    }

    public String getEmail() {
        return this.email;
    }

    public String getNombre() {
        return this.nombre;
    }

    public String getApellido() {
        return this.apellido;
    }

    public Rol getRol() {
        return this.rol;
    }

    public LocalDate getFechaAlta() {
        return this.fechaAlta;
    }

}
