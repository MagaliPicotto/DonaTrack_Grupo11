package com.donaciones.serviciodonacionesydonantes.usuario.service;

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
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;
import com.donaciones.serviciodonacionesydonantes.usuario.dto.PersonaUsuarioResponse;

/**
 * Vínculo entre los usuarios de Keycloak y las personas de este servicio (columna persona.id_usuario). Es la fuente
 * para saber "quién es" un usuario: el resto de los servicios le preguntan acá.
 */
@Service
public class GestorPersonasUsuario {

    private final PersonaRepository personaRepository;
    private final DonanteRepository donanteRepository;
    private final EntidadBeneficiariaRepository entidadRepository;

    public GestorPersonasUsuario(PersonaRepository personaRepository, DonanteRepository donanteRepository,
            EntidadBeneficiariaRepository entidadRepository) {
        this.personaRepository = personaRepository;
        this.donanteRepository = donanteRepository;
        this.entidadRepository = entidadRepository;
    }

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

    @Transactional(readOnly = true)
    public PersonaUsuarioResponse porEmail(String email) {
        return personaRepository.buscarPorEmail(email)
            .map(this::respuesta)
            .orElseThrow(() -> new NoEncontradoException("No hay una persona con el email " + email));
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

    /** 409 si el usuario ya está vinculado a otra persona. */
    public void validarUsuarioLibre(String idUsuario, UUID idPersonaPropia) {
        personaRepository.buscarPorIdUsuario(idUsuario)
            .filter(otra -> !otra.getId().equals(idPersonaPropia))
            .ifPresent(otra -> {
                throw new ConflictoException("El usuario " + idUsuario + " ya está vinculado a otra persona.");
            });
    }

    private PersonaUsuarioResponse respuesta(Persona persona) {
        UUID idDonante = donanteRepository.buscarPorId(persona.getId()).map(Donante::getId).orElse(null);
        UUID idEntidad = entidadRepository.buscarPorIdPersona(persona.getId()).map(EntidadBeneficiaria::getId).orElse(null);
        return new PersonaUsuarioResponse(persona.getId(), persona.getIdUsuario(), persona.getTipoPersona().name(),
            idDonante, idEntidad);
    }
}
