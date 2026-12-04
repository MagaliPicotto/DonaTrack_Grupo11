package com.donatrack.cliente.web;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.donatrack.cliente.publico.vista.Etiquetas;
import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.seguridad.UsuarioWeb;
import com.donatrack.cliente.ui.Ui.Cuenta;

/** Datos que usan todas las vistas (por ejemplo, la navbar muestra invitado o usuario). */
@ControllerAdvice
public class DatosComunesVista {

    private static final Etiquetas ETIQUETAS = new Etiquetas();

    /** Usuario logueado, o null si es un visitante. */
    @ModelAttribute("usuarioActual")
    public UsuarioWeb usuarioActual() {
        return UsuarioActual.obtener();
    }

    /**
     * Datos del modal "Mi cuenta" para las pantallas de autenticación (registro, completar el registro con Google,
     * cambiar contraseña), que no tienen la navegación de un área. Null si es un visitante.
     */
    @ModelAttribute("cuentaActual")
    public Cuenta cuentaActual() {
        UsuarioWeb usuario = UsuarioActual.obtener();
        if (usuario == null) {
            return null;
        }
        String nombre = usuario.getNombre() == null || usuario.getNombre().isBlank() ? usuario.getEmail() : usuario.getNombre();
        return new Cuenta(nombre, usuario.getEmail(), ETIQUETAS.rol(usuario.getRol()), PanelesPorRol.inicio(usuario.getRol()), true);
    }
}
