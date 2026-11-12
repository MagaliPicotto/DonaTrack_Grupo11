package com.donaciones.serviciodonacionesydonantes.seguridad;

/**
 * Quién hace el pedido. Para un usuario: su id en Keycloak (sub), email y rol de DonaTrack. Para otro servicio que
 * llamó con el token interno: {@link #SERVICIO}.
 */
public record UsuarioAutenticado(String idUsuario, String email, String rol) {

    public static final UsuarioAutenticado SERVICIO = new UsuarioAutenticado(null, null, Roles.SERVICIO);

    public boolean esServicio() {
        return Roles.SERVICIO.equals(rol);
    }
}
