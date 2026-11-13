package com.donatrack.cliente.web;

import org.springframework.ui.Model;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

/**
 * Toast con el resultado de una acción en las áreas privadas (fragmento areas/comunes :: aviso).
 * Usa los mismos atributos que el área de administración: avisoTono, avisoTitulo, avisoTexto.
 */
public final class Avisos {

    private Avisos() {
    }

    /** Aviso que se muestra después de redirigir. tono: success | info | warning | danger. */
    public static void avisar(RedirectAttributes redirect, String tono, String titulo, String texto) {
        redirect.addFlashAttribute("avisoTono", tono);
        redirect.addFlashAttribute("avisoTitulo", titulo);
        redirect.addFlashAttribute("avisoTexto", texto);
    }

    /** Aviso en la misma respuesta (por ejemplo, un formulario con errores). */
    public static void avisar(Model model, String tono, String titulo, String texto) {
        model.addAttribute("avisoTono", tono);
        model.addAttribute("avisoTitulo", titulo);
        model.addAttribute("avisoTexto", texto);
    }

}
