package com.donaciones.serviciodonacionesydonantes.seguridad;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;
import com.donaciones.serviciodonacionesydonantes.usuario.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.usuario.service.GestorPersonasUsuario;

/**
 * Chequeos de propiedad para {@code @PreAuthorize} (como {@code @autorizacion.esDonante(#id)}): un donante solo opera
 * sobre lo suyo y una entidad sobre lo suyo. El rol lo chequea la propia expresión; acá se compara la persona del
 * usuario (persona.id_usuario) con la dueña del recurso. Si el recurso no existe devuelve false (403), así no se
 * puede averiguar qué ids existen.
 */
@Component("autorizacion")
public class Autorizacion {

    private final GestorPersonasUsuario personas;
    private final GestorDonaciones gestorDonaciones;
    private final AsignacionRepository asignacionRepository;
    private final GestorNecesidades gestorNecesidades;

    public Autorizacion(GestorPersonasUsuario personas, GestorDonaciones gestorDonaciones,
            AsignacionRepository asignacionRepository, GestorNecesidades gestorNecesidades) {
        this.personas = personas;
        this.gestorDonaciones = gestorDonaciones;
        this.asignacionRepository = asignacionRepository;
        this.gestorNecesidades = gestorNecesidades;
    }

    /** El usuario es el donante {@code idDonante}. */
    public boolean esDonante(UUID idDonante) {
        return idDonante != null && idDonante.equals(idDonanteActual());
    }

    /** El usuario es la entidad beneficiaria {@code idEntidad}. */
    public boolean esEntidad(UUID idEntidad) {
        return idEntidad != null && idEntidad.equals(idEntidadActual());
    }

    /** El usuario es el donante de la donación independiente. */
    @Transactional(readOnly = true)
    public boolean esDonanteDeDonacionIndependiente(UUID idDonacionIndependiente) {
        return esDonante(siExiste(() -> gestorDonaciones.buscarDonacionIndependiente(idDonacionIndependiente)
            .getDonacion().getDonante().getId()));
    }

    /** El usuario es la entidad a la que se asignó la donación independiente. */
    @Transactional(readOnly = true)
    public boolean esEntidadDeDonacionIndependiente(UUID idDonacionIndependiente) {
        return esEntidad(siExiste(() -> asignacionRepository.buscarPorDonacion(idDonacionIndependiente)
            .map(asignacion -> asignacion.getEntidad().getId())
            .orElse(null)));
    }

    /** Donante o entidad asignada de la donación independiente. */
    @Transactional(readOnly = true)
    public boolean participaDeDonacionIndependiente(UUID idDonacionIndependiente) {
        return esDonanteDeDonacionIndependiente(idDonacionIndependiente)
            || esEntidadDeDonacionIndependiente(idDonacionIndependiente);
    }

    /** El usuario es el donante de la donación original (la que se registra con todos los bienes). */
    @Transactional(readOnly = true)
    public boolean esDonanteDeDonacion(UUID idDonacion) {
        return esDonante(siExiste(() -> gestorDonaciones.buscarDonacion(idDonacion).getDonante().getId()));
    }

    /** El usuario es la entidad dueña de la necesidad. */
    @Transactional(readOnly = true)
    public boolean esEntidadDeNecesidad(UUID idNecesidad) {
        return esEntidad(siExiste(() -> gestorNecesidades.obtenerNecesidad(idNecesidad).entidadBeneficiaria().getId()));
    }

    private UUID idDonanteActual() {
        return personaActual().map(PersonaUsuarioResponse::idDonante).orElse(null);
    }

    private UUID idEntidadActual() {
        return personaActual().map(PersonaUsuarioResponse::idEntidad).orElse(null);
    }

    private Optional<PersonaUsuarioResponse> personaActual() {
        UsuarioAutenticado usuario = UsuarioActual.obtener();
        if (usuario == null || usuario.idUsuario() == null) {
            return Optional.empty();
        }
        return personas.porUsuario(usuario.idUsuario());
    }

    private static UUID siExiste(Supplier<UUID> dueno) {
        try {
            return dueno.get();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
