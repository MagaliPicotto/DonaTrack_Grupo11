package com.donatrack.autenticacion.sesion.dto;

import com.donatrack.autenticacion.usuario.dominio.Usuario;

/** Datos del usuario logueado. Los ids de persona/entidad los da el servicio de donaciones (GET /personas/yo). */
public record UsuarioActualResponse(
    String idUsuario,
    String email,
    String nombre,
    String apellido,
    String rol,
    boolean debeCambiarContrasena
) {

    public static UsuarioActualResponse de(Usuario usuario) {
        return new UsuarioActualResponse(usuario.getId(), usuario.getEmail(), usuario.getNombre(),
            usuario.getApellido(), usuario.getRol() == null ? null : usuario.getRol().name(),
            usuario.debeCambiarContrasena());
    }
}
