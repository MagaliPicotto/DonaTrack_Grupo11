package com.donatrack.cliente.web;

import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import com.donatrack.cliente.publico.api.dto.UsuarioSesion;
import com.donatrack.cliente.publico.vista.Etiquetas;
import com.donatrack.cliente.publico.web.NavegacionPublica;
import com.donatrack.cliente.seguridad.UsuarioActual;
import com.donatrack.cliente.ui.Ui.Cuenta;
import com.donatrack.cliente.ui.Ui.EnlaceNav;

import jakarta.servlet.http.HttpServletRequest;

/**
 * Navegación común de las áreas privadas (donante, entidad, administración y chofer): pestañas de cada área,
 * usuario de la barra, inicio del área y pie de página. Así las tres áreas se ven y navegan igual.
 * El rol de cada ruta lo controla SeguridadWebConfig; acá solo se muestra el usuario logueado.
 */
@ControllerAdvice(basePackages = {
        "com.donatrack.cliente.web.donante",
        "com.donatrack.cliente.web.entidad",
        "com.donatrack.cliente.web.admin",
        "com.donatrack.cliente.web.chofer"})
public class NavegacionAreas {

    private static final Etiquetas ETIQUETAS = new Etiquetas();

    // ------------------------------------------------------------ pestañas de cada área

    public static List<EnlaceNav> pestanasDonante(String activa) {
        return List.of(
                new EnlaceNav("Inicio", PanelesPorRol.DONANTE, "inicio".equals(activa)),
                new EnlaceNav("Mis donaciones", "/donante/donaciones", "donaciones".equals(activa)),
                new EnlaceNav("Entidades", "/donante/entidades", "entidades".equals(activa)),
                new EnlaceNav("Incentivos", "/donante/incentivos", "incentivos".equals(activa)),
                new EnlaceNav("Mi impacto", "/donante/impacto", "impacto".equals(activa)),
                new EnlaceNav("Mi perfil", "/donante/perfil", "perfil".equals(activa)));
    }

    public static List<EnlaceNav> pestanasEntidad(String activa) {
        return List.of(
                new EnlaceNav("Inicio", PanelesPorRol.ENTIDAD, "inicio".equals(activa)),
                new EnlaceNav("Mis necesidades", "/entidad/necesidades", "necesidades".equals(activa)),
                new EnlaceNav("Donaciones asignadas", "/entidad/donaciones", "donaciones".equals(activa)));
    }

    public static List<EnlaceNav> pestanasChofer(String activa) {
        return List.of(
                new EnlaceNav("Rutas del día", PanelesPorRol.CHOFER, "rutas".equals(activa)),
                new EnlaceNav("Hoja de ruta", "/chofer/hoja-de-ruta", "hoja".equals(activa)));
    }

    // ------------------------------------------------------------ datos comunes del modelo

    /** Página de notificaciones del área (la campana de la barra); null si el rol no tiene. */
    @ModelAttribute("notificacionesArea")
    public String notificacionesArea(HttpServletRequest request) {
        return switch (rolDeLaRuta(request)) {
            case "DONANTE" -> "/donante/notificaciones";
            case "ENTIDAD" -> "/entidad/notificaciones";
            default -> null;
        };
    }

    /** Cantidad de notificaciones nuevas para la campana (datos de muestra). */
    @ModelAttribute("notificacionesNuevas")
    public int notificacionesNuevas(HttpServletRequest request) {
        return switch (rolDeLaRuta(request)) {
            case "DONANTE", "ENTIDAD" -> 1;
            default -> 0;
        };
    }

    @ModelAttribute("inicioArea")
    public String inicioArea(HttpServletRequest request) {
        return PanelesPorRol.inicio(rolDeLaRuta(request));
    }

    /** Nombre de la barra: el del usuario logueado. */
    @ModelAttribute("usuarioArea")
    public String usuarioArea(HttpServletRequest request) {
        return usuario(request).nombre();
    }

    /** Datos del modal "Mi cuenta" (fragments/user-modal). */
    @ModelAttribute("cuentaUsuario")
    public Cuenta cuentaUsuario(HttpServletRequest request) {
        UsuarioSesion usuario = usuario(request);
        return new Cuenta(usuario.nombre(), usuario.email(), ETIQUETAS.rol(usuario.rol()),
                PanelesPorRol.inicio(usuario.rol()), UsuarioActual.obtener() != null);
    }

    /** El usuario logueado; sin sesión (no pasa en producción: las rutas exigen login) queda un usuario genérico del rol de la ruta. */
    private static UsuarioSesion usuario(HttpServletRequest request) {
        UsuarioSesion logueado = NavegacionPublica.deSesion(UsuarioActual.obtener());
        return logueado != null ? logueado : new UsuarioSesion("", "Usuario", rolDeLaRuta(request));
    }

    @ModelAttribute("footerEnlaces")
    public List<EnlaceNav> footerEnlaces() {
        return List.of(
                new EnlaceNav("Sitio público", "/", false),
                new EnlaceNav("Privacidad", "/legal#privacidad", false),
                new EnlaceNav("Accesibilidad", "/legal#accesibilidad", false),
                new EnlaceNav("Términos", "/legal#terminos", false));
    }

    private static String rolDeLaRuta(HttpServletRequest request) {
        String ruta = request.getRequestURI().substring(request.getContextPath().length());
        if (ruta.startsWith(PanelesPorRol.ADMIN)) {
            return "ADMIN";
        }
        if (ruta.startsWith(PanelesPorRol.ENTIDAD)) {
            return "ENTIDAD";
        }
        if (ruta.startsWith(PanelesPorRol.CHOFER)) {
            return "CHOFER";
        }
        return "DONANTE";
    }

}
