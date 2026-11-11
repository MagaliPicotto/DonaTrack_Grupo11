package com.donaciones.serviciodonacionesydonantes.persona.services;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donante.repositories.DonanteRepository;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;
import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaActualResponse;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.repositories.PersonaRepository;

/** Resuelve la persona del usuario logueado (claim {@code sub}) y cuándo un alta debe vincularla. */
@Service
public class PersonaActualService {

    private static final Set<String> ROLES_DE_DOMINIO = Set.of("ADMIN", "DONANTE", "ENTIDAD_BENEFICIARIA", "SERVICIO");

    private final PersonaRepository personaRepository;
    private final DonanteRepository donanteRepository;
    private final EntidadBeneficiariaRepository entidadRepository;
    private final NecesidadRepository necesidadRepository;

    public PersonaActualService(PersonaRepository personaRepository, DonanteRepository donanteRepository,
            EntidadBeneficiariaRepository entidadRepository, NecesidadRepository necesidadRepository) {
        this.personaRepository = personaRepository;
        this.donanteRepository = donanteRepository;
        this.entidadRepository = entidadRepository;
        this.necesidadRepository = necesidadRepository;
    }

    public PersonaActualResponse actual() {
        Authentication autenticacion = autenticacion();
        String idUsuario = idUsuario(autenticacion);
        List<String> roles = roles(autenticacion);
        Optional<Persona> persona = personaRepository.buscarPorUsuario(idUsuario);

        boolean registroCompleto = persona.isPresent() || roles.contains("ADMIN") || roles.contains("SERVICIO");
        return new PersonaActualResponse(
            persona.map(Persona::getId).orElse(null),
            persona.map(PersonaActualService::tipo).orElse(null),
            roles,
            donanteRepository.buscarPorUsuario(idUsuario).map(d -> d.getId()).orElse(null),
            entidadRepository.buscarPorUsuario(idUsuario).map(e -> e.getId()).orElse(null),
            registroCompleto);
    }

    /**
     * Id de Keycloak al que hay que vincular una persona que se está dando de alta, o vacío cuando quien llama
     * es un admin o un servicio (crean personas de otros y no quedan asociadas a sí mismos).
     */
    public Optional<String> idUsuarioAVincular() {
        Authentication autenticacion = autenticacion();
        List<String> roles = roles(autenticacion);
        if (roles.contains("ADMIN") || roles.contains("SERVICIO")) {
            return Optional.empty();
        }
        return Optional.of(idUsuario(autenticacion));
    }

    /** Falla con 409 si ese usuario ya tiene una persona (un usuario es un donante o una entidad, no ambos). */
    public void exigirSinPersona(String idUsuario) {
        if (personaRepository.buscarPorUsuario(idUsuario).isPresent()) {
            throw new ConflictoException("El usuario ya tiene una persona registrada");
        }
    }

    public boolean esElDonante(Authentication autenticacion, UUID idDonante) {
        if (idDonante == null) {
            return false;
        }
        return donanteRepository.buscarPorUsuario(idUsuario(autenticacion))
            .map(donante -> idDonante.equals(donante.getId()))
            .orElse(false);
    }

    public boolean esLaEntidad(Authentication autenticacion, UUID idEntidad) {
        if (idEntidad == null) {
            return false;
        }
        return entidadRepository.buscarPorUsuario(idUsuario(autenticacion))
            .map(entidad -> idEntidad.equals(entidad.getId()))
            .orElse(false);
    }

    /** La necesidad pertenece a la entidad vinculada al usuario. Si no existe, no autoriza. */
    public boolean esLaEntidadDeLaNecesidad(Authentication autenticacion, UUID idNecesidad) {
        if (idNecesidad == null) {
            return false;
        }
        return necesidadRepository.buscarPorId(idNecesidad)
            .map(Necesidad::entidadBeneficiaria)
            .filter(entidad -> entidad != null && entidad.getId() != null)
            .map(entidad -> esLaEntidad(autenticacion, entidad.getId()))
            .orElse(false);
    }

    private static Authentication autenticacion() {
        return SecurityContextHolder.getContext().getAuthentication();
    }

    private static String idUsuario(Authentication autenticacion) {
        if (autenticacion != null && autenticacion.getPrincipal() instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return null;
    }

    private static List<String> roles(Authentication autenticacion) {
        if (autenticacion == null) {
            return List.of();
        }
        return autenticacion.getAuthorities().stream()
            .map(GrantedAuthority::getAuthority)
            .filter(rol -> rol.startsWith("ROLE_"))
            .map(rol -> rol.substring("ROLE_".length()))
            .filter(ROLES_DE_DOMINIO::contains)
            .toList();
    }

    /** La API habla de HUMANA/JURIDICA; la columna guarda FISICA/JURIDICA. */
    private static String tipo(Persona persona) {
        return persona instanceof PersonaHumana ? "HUMANA" : "JURIDICA";
    }
}
