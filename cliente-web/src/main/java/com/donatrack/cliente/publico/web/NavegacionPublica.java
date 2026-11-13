package com.donatrack.cliente.publico.web;

import java.util.List;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.donatrack.cliente.publico.api.dto.UsuarioDemo;
import com.donatrack.cliente.publico.vista.Etiquetas;
import com.donatrack.cliente.ui.Ui.Cuenta;
import com.donatrack.cliente.ui.Ui.EnlaceNav;
import com.donatrack.cliente.web.InicioController;
import com.donatrack.cliente.web.PanelesPorRol;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;

/**
 * Datos comunes de las páginas públicas: enlaces de la navbar de visitante (con el activo marcado),
 * el usuario de la sesión de demostración y el helper de etiquetas.
 * Se limita a los controllers del paquete publico y a la landing; no depende de otros beans.
 */
@ControllerAdvice(basePackages = "com.donatrack.cliente.publico", assignableTypes = InicioController.class)
public class NavegacionPublica {

    /** Atributo de sesión del login de demostración (se reemplaza por la sesión de Keycloak). */
    public static final String USUARIO_DEMO = "usuarioDemo";

    private static final Etiquetas ETIQUETAS = new Etiquetas();

    @ModelAttribute("navEnlaces")
    public List<EnlaceNav> navEnlaces(HttpServletRequest request) {
        String contexto = request.getContextPath();
        String ruta = request.getRequestURI().substring(contexto.length());
        return List.of(
                new EnlaceNav("Mapa de donaciones", contexto + "/mapa", ruta.startsWith("/mapa")),
                new EnlaceNav("Galería", contexto + "/galeria", ruta.startsWith("/galeria")),
                new EnlaceNav("Entidades", contexto + "/entidades", ruta.startsWith("/entidades")));
    }

    @ModelAttribute(USUARIO_DEMO)
    public UsuarioDemo usuarioDemo(HttpServletRequest request) {
        HttpSession sesion = request.getSession(false);
        return sesion == null ? null : (UsuarioDemo) sesion.getAttribute(USUARIO_DEMO);
    }

    /** Panel del usuario logueado (destino de «Ir a mi panel»); null si no hay sesión. */
    @ModelAttribute("panelUsuario")
    public String panelUsuario(HttpServletRequest request) {
        UsuarioDemo usuario = usuarioDemo(request);
        return usuario == null ? null : PanelesPorRol.inicio(usuario.rol());
    }

    /** Datos del modal "Mi cuenta" de la barra; null si no hay sesión. */
    @ModelAttribute("cuentaUsuario")
    public Cuenta cuentaUsuario(HttpServletRequest request) {
        UsuarioDemo usuario = usuarioDemo(request);
        return usuario == null ? null : new Cuenta(usuario.nombre(), usuario.email(), ETIQUETAS.rol(usuario.rol()),
                PanelesPorRol.inicio(usuario.rol()), true);
    }

    @ModelAttribute("etiquetas")
    public Etiquetas etiquetas() {
        return ETIQUETAS;
    }

}
