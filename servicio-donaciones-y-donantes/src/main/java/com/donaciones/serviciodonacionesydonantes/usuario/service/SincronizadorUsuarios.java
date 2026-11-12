package com.donaciones.serviciodonacionesydonantes.usuario.service;

import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;

/**
 * Mantiene el usuario de una persona al día con sus datos en este servicio. Se llama <b>antes</b> de guardar el
 * cambio: si autenticación lo rechaza o no responde, la persona queda como estaba (no hay persona dada de baja con
 * usuario habilitado, ni email de ingreso distinto del contacto MAIL).
 */
@Component
public class SincronizadorUsuarios {

    private final ClienteAutenticacion autenticacion;
    private final PersonaRepository personaRepository;

    public SincronizadorUsuarios(ClienteAutenticacion autenticacion, PersonaRepository personaRepository) {
        this.autenticacion = autenticacion;
        this.personaRepository = personaRepository;
    }

    /** 409 si el usuario ya está vinculado a otra persona. */
    public void validarUsuarioLibre(String idUsuario) {
        if (idUsuario != null && personaRepository.buscarPorIdUsuario(idUsuario).isPresent()) {
            throw new ConflictoException("El usuario " + idUsuario + " ya está vinculado a otra persona.");
        }
    }

    /** La persona se da de baja: su usuario queda deshabilitado (ya no puede iniciar sesión). */
    public void alDarDeBaja(Persona persona) {
        if (persona.tieneUsuario()) {
            autenticacion.deshabilitarUsuario(persona.getIdUsuario());
        }
    }

    /**
     * Cambió el contacto MAIL de la persona: pasa a ser su email de ingreso. Una persona con usuario no puede quedarse
     * sin contacto MAIL (400) ni usar un email que ya es de otro usuario (409).
     */
    public void alCambiarEmail(Persona persona, String emailAnterior, String emailNuevo) {
        if (!persona.tieneUsuario()) {
            return;
        }
        if (emailNuevo == null || emailNuevo.isBlank()) {
            throw new SolicitudInvalidaException("Una persona con usuario debe tener un contacto MAIL: es su email de ingreso.");
        }
        if (!emailNuevo.equalsIgnoreCase(emailAnterior)) {
            autenticacion.cambiarEmail(persona.getIdUsuario(), emailNuevo.trim());
        }
    }
}
