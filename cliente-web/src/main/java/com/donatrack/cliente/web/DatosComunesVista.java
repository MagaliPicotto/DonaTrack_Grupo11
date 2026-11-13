package com.donatrack.cliente.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.seguridad.UsuarioWeb;

/** Datos que usan todas las vistas (por ejemplo, la navbar muestra invitado o usuario). */
@ControllerAdvice
public class DatosComunesVista {

    /** Usuario logueado, o null si es un visitante. */
    @ModelAttribute("usuarioActual")
    public UsuarioWeb usuarioActual() {
        return UsuarioActual.obtener();
    }
}
