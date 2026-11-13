package com.donatrack.cliente.seguridad;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/** Si el token ya no sirve, se cierra la sesión del front y se manda al login. */
@ControllerAdvice
public class ManejadorSesionVencida {

    @ExceptionHandler(SesionVencidaException.class)
    public String sesionVencida(HttpServletRequest pedido) {
        HttpSession sesion = pedido.getSession(false);
        if (sesion != null) {
            sesion.invalidate();
        }
        SecurityContextHolder.clearContext();
        return "redirect:/login?vencida";
    }
}
