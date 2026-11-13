package com.donaciones.serviciodonacionesydonantes.autorizacion.models;

/**
 * Quién hace el pedido en curso. Para una persona: su id en Keycloak, email y rol. Para otro servicio de DonaTrack que
 * llamó con el token interno: solo el rol SERVICIO, sin id ni email.
 */
public class UsuarioLogueado {

    private final String idUsuario;
    private final String email;
    private final Rol rol;

    public UsuarioLogueado(String idUsuario, String email, Rol rol) {
        this.idUsuario = idUsuario;
        this.email = email;
        this.rol = rol;
    }

    public String getIdUsuario() {
        return idUsuario;
    }

    public String getEmail() {
        return email;
    }

    public Rol getRol() {
        return rol;
    }
}
