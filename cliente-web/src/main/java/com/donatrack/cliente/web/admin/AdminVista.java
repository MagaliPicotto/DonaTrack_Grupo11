package com.donatrack.cliente.web.admin;

import java.util.List;
import java.util.Map;

import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.donatrack.cliente.ui.Ui.EnlaceNav;

/** Datos comunes de las vistas de administración: navegación y avisos de resultado (el usuario lo agrega NavegacionAreas). */
final class AdminVista {

    static final String DONACIONES = "donaciones";
    static final String CATEGORIAS = "categorias";
    static final String ASIGNACION = "asignacion";
    static final String DONANTES = "donantes";
    static final String ENTIDADES = "entidades";
    static final String CAMIONES = "camiones";
    static final String RANKING = "ranking";
    static final String USUARIOS = "usuarios";
    static final String PANEL = "panel";

    private AdminVista() {
    }

    /** Agrega la barra de navegación con la sección activa. */
    static void preparar(Model model, String seccion) {
        model.addAttribute("navEnlaces", List.of(
                new EnlaceNav("Panel", "/admin", PANEL.equals(seccion)),
                new EnlaceNav("Donaciones", "/admin/donaciones", DONACIONES.equals(seccion)),
                new EnlaceNav("Categorías", "/admin/categorias", CATEGORIAS.equals(seccion)),
                new EnlaceNav("Asignación", "/admin/asignacion", ASIGNACION.equals(seccion)),
                new EnlaceNav("Donantes", "/admin/donantes", DONANTES.equals(seccion)),
                new EnlaceNav("Entidades", "/admin/entidades", ENTIDADES.equals(seccion)),
                new EnlaceNav("Camiones", "/admin/camiones", CAMIONES.equals(seccion)),
                new EnlaceNav("Ranking", "/admin/ranking", RANKING.equals(seccion)),
                new EnlaceNav("Usuarios internos", "/admin/usuarios", USUARIOS.equals(seccion))));
        if (!model.containsAttribute("errores")) {
            model.addAttribute("errores", Map.of());
        }
    }

    /** Aviso que se muestra después de redirigir (banner con el resultado de la acción). */
    static void avisar(RedirectAttributes redirect, String tono, String titulo, String texto) {
        redirect.addFlashAttribute("avisoTono", tono);
        redirect.addFlashAttribute("avisoTitulo", titulo);
        redirect.addFlashAttribute("avisoTexto", texto);
    }

    /** Aviso para la misma respuesta (sin redirección), por ejemplo un formulario con errores. */
    static void avisar(Model model, String tono, String titulo, String texto) {
        model.addAttribute("avisoTono", tono);
        model.addAttribute("avisoTitulo", titulo);
        model.addAttribute("avisoTexto", texto);
    }

}
