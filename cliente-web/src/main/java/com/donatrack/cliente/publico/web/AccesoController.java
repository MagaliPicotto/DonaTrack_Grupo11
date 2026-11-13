package com.donatrack.cliente.publico.web;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseStatus;

/**
 * Páginas de sesión expirada y sin permiso. El login, el registro y la recuperación de contraseña
 * son del login real: {@code com.donatrack.cliente.web.autenticacion.AutenticacionController}.
 */
@Controller
public class AccesoController {

    @GetMapping("/sesion-expirada")
    public String sesionExpirada() {
        return "publico/sesion-expirada";
    }

    @GetMapping("/sin-permiso")
    @ResponseStatus(HttpStatus.FORBIDDEN)
    public String sinPermiso() {
        return "publico/sin-permiso";
    }

}
