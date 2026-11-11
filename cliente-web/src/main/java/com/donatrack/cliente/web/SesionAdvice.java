package com.donatrack.cliente.web;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ModelAttribute;

import jakarta.servlet.http.HttpSession;

/** Datos de la sesión que usan todas las vistas (la barra de navegación). */
@ControllerAdvice
public class SesionAdvice {

    private static final Logger log = LoggerFactory.getLogger(SesionAdvice.class);
    private static final String PERSONA_EN_SESION = "personaActual";

    private final ObjectProvider<PersonaActualCliente> personaActualCliente;

    public SesionAdvice(ObjectProvider<PersonaActualCliente> personaActualCliente) {
        this.personaActualCliente = personaActualCliente;
    }

    /** Nombre del usuario logueado, o null si es un invitado. */
    @ModelAttribute("usuarioActual")
    public String usuarioActual(@AuthenticationPrincipal OidcUser usuario) {
        if (usuario == null) {
            return null;
        }
        return usuario.getFullName() != null ? usuario.getFullName() : usuario.getPreferredUsername();
    }

    /**
     * Persona del usuario en DonaTrack ({@code GET /personas/actual}). Queda en la sesión HTTP para no
     * pedirla en cada página; si donaciones no responde, la vista sigue renderizando sin ese dato.
     */
    @ModelAttribute("personaActual")
    public PersonaActual personaActual(@AuthenticationPrincipal OidcUser usuario, HttpSession sesion) {
        if (usuario == null) {
            return null;
        }
        Object guardada = sesion.getAttribute(PERSONA_EN_SESION);
        if (guardada instanceof PersonaActual persona) {
            return persona;
        }
        PersonaActualCliente cliente = personaActualCliente.getIfAvailable();
        if (cliente == null) {
            return null;
        }
        try {
            PersonaActual persona = cliente.obtener();
            sesion.setAttribute(PERSONA_EN_SESION, persona);
            return persona;
        } catch (RuntimeException e) {
            log.warn("No se pudo leer la persona del usuario: {}", e.getMessage());
            return null;
        }
    }
}
