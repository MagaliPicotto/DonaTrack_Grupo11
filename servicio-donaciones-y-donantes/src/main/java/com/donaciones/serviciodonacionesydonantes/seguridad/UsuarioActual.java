package com.donaciones.serviciodonacionesydonantes.seguridad;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Acceso al usuario del pedido en curso (lo deja el {@link FiltroAutenticacion}). */
public final class UsuarioActual {

    private UsuarioActual() {
    }

    /** Usuario autenticado, o null si el pedido es anónimo. */
    public static UsuarioAutenticado obtener() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioAutenticado usuario) {
            return usuario;
        }
        return null;
    }
}
