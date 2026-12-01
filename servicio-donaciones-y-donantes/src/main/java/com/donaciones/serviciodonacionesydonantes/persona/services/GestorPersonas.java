package com.donaciones.serviciodonacionesydonantes.persona.services;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.repositories.DonanteRepository;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.ClienteAutenticacion;

/**
 * El puente entre las personas de este servicio y sus usuarios de Keycloak (columna persona.id_usuario):
 * <ul>
 *   <li>de usuario a persona: "¿qué donante o entidad es este usuario?" (lo preguntan el front y los otros servicios);</li>
 *   <li>de persona a usuario: cuando la persona se da de baja o cambia su email, se actualiza su usuario.</li>
 * </ul>
 */
@Service
public class GestorPersonas {

    private final PersonaRepository personaRepository;
    private final DonanteRepository donanteRepository;
    private final EntidadBeneficiariaRepository entidadRepository;
    private final ClienteAutenticacion clienteAutenticacion;

    public GestorPersonas(PersonaRepository personaRepository, DonanteRepository donanteRepository,
            EntidadBeneficiariaRepository entidadRepository, ClienteAutenticacion clienteAutenticacion) {
        this.personaRepository = personaRepository;
        this.donanteRepository = donanteRepository;
        this.entidadRepository = entidadRepository;
        this.clienteAutenticacion = clienteAutenticacion;
    }

    // — De usuario a persona —

    /** Persona del usuario, o vacío si el usuario no tiene persona (admins, choferes). */
    @Transactional(readOnly = true)
    public Optional<PersonaUsuarioResponse> porUsuario(String idUsuario) {
        return personaRepository.buscarPorIdUsuario(idUsuario).map(this::respuesta);
    }

    @Transactional(readOnly = true)
    public PersonaUsuarioResponse porUsuarioOFallar(String idUsuario) {
        return porUsuario(idUsuario)
            .orElseThrow(() -> new NoEncontradoException("El usuario " + idUsuario + " no tiene una persona asociada."));
    }

    /** Si ya hay una persona con ese contacto MAIL (registrada, cargada por un admin o importada por CSV). */
    @Transactional(readOnly = true)
    public boolean existeConEmail(String email) {
        return email != null && personaRepository.buscarPorEmail(email.trim()).isPresent();
    }

    /** Le da usuario a una persona que no tenía. 409 si ya tiene otro o si el usuario ya es de otra persona. */
    @Transactional
    public void vincular(UUID idPersona, String idUsuario) {
        Persona persona = personaRepository.buscarPorId(idPersona)
            .orElseThrow(() -> new NoEncontradoException("No existe la persona " + idPersona));
        validarUsuarioLibre(idUsuario, idPersona);
        if (persona.tieneUsuario()) {
            if (persona.getIdUsuario().equals(idUsuario)) {
                return;
            }
            throw new ConflictoException("La persona " + idPersona + " ya tiene usuario.");
        }
        persona.setIdUsuario(idUsuario);
        personaRepository.guardar(persona);
    }

    /**
     * 409 si el usuario ya está vinculado a otra persona. {@code idPersonaPropia} es null cuando la persona es nueva.
     * Sin usuario (null) no hay nada que validar.
     */
    public void validarUsuarioLibre(String idUsuario, UUID idPersonaPropia) {
        if (idUsuario == null) {
            return;
        }
        personaRepository.buscarPorIdUsuario(idUsuario)
            .filter(otra -> idPersonaPropia == null || !idPersonaPropia.equals(otra.getId()))
            .ifPresent(otra -> {
                throw new ConflictoException("El usuario " + idUsuario + " ya está vinculado a otra persona.");
            });
    }

    // — De persona a usuario (se llama ANTES de guardar: si autenticación falla, la persona queda como estaba) —

    /** La persona se da de baja: su usuario queda deshabilitado (ya no puede iniciar sesión). */
    public void alDarDeBaja(Persona persona) {
        if (persona.tieneUsuario()) {
            clienteAutenticacion.deshabilitarUsuario(persona.getIdUsuario());
        }
    }

    /** La persona se reactivó: su usuario vuelve a estar habilitado (puede iniciar sesión con su contraseña). */
    public void alReactivar(Persona persona) {
        if (persona.tieneUsuario()) {
            clienteAutenticacion.habilitarUsuario(persona.getIdUsuario());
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
            clienteAutenticacion.cambiarEmail(persona.getIdUsuario(), emailNuevo.trim());
        }
    }

    private PersonaUsuarioResponse respuesta(Persona persona) {
        UUID idDonante = donanteRepository.buscarPorId(persona.getId()).map(Donante::getId).orElse(null);
        UUID idEntidad = entidadRepository.buscarPorIdPersona(persona.getId()).map(EntidadBeneficiaria::getId).orElse(null);
        return new PersonaUsuarioResponse(persona.getId(), persona.getIdUsuario(), persona.getTipoPersona().name(),
            idDonante, idEntidad);
    }
}
