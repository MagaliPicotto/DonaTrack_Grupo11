package com.donatrack.cliente.seguridad;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** Usuario logueado del pedido en curso, o null si es un visitante. */
public final class UsuarioActual {

    private UsuarioActual() {
    }

    public static UsuarioWeb obtener() {
        Authentication autenticacion = SecurityContextHolder.getContext().getAuthentication();
        if (autenticacion != null && autenticacion.getPrincipal() instanceof UsuarioWeb usuario) {
            return usuario;
        }
        return null;
    }
}
