package com.donaciones.serviciodonacionesydonantes.autorizacion.services;

import java.util.Optional;
import java.util.UUID;
import java.util.function.Supplier;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.excepciones.SinPermisoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;
import com.donaciones.serviciodonacionesydonantes.persona.dto.PersonaUsuarioResponse;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

/**
 * El "¿es tuyo?": un donante solo opera sobre lo suyo y una entidad sobre lo suyo. El rol ya lo chequeó el
 * interceptor con {@code @Roles}; los controllers llaman acá al empezar. ADMIN y SERVICIO pasan siempre. Si no es suyo
 * responde 403, y también si el recurso no existe, así no se puede averiguar qué ids existen.
 */
@Component
public class VerificadorPropiedad {

    private static final String SIN_PERMISO = "No tenés permiso para realizar esta operación.";

    private final GestorUsuarioActual usuarioActual;
    private final GestorPersonas personas;
    private final GestorDonaciones gestorDonaciones;
    private final AsignacionRepository asignacionRepository;
    private final GestorNecesidades gestorNecesidades;

    public VerificadorPropiedad(GestorUsuarioActual usuarioActual, GestorPersonas personas,
            GestorDonaciones gestorDonaciones, AsignacionRepository asignacionRepository,
            GestorNecesidades gestorNecesidades) {
        this.usuarioActual = usuarioActual;
        this.personas = personas;
        this.gestorDonaciones = gestorDonaciones;
        this.asignacionRepository = asignacionRepository;
        this.gestorNecesidades = gestorNecesidades;
    }

    /** El usuario es el donante {@code idDonante}. */
    public void exigirDonante(UUID idDonante) {
        exigir(() -> esDonante(idDonante));
    }

    /** El usuario es la entidad beneficiaria {@code idEntidad}. */
    public void exigirEntidad(UUID idEntidad) {
        exigir(() -> esEntidad(idEntidad));
    }

    /** El usuario es la entidad a la que se asignó la donación independiente. */
    @Transactional(readOnly = true)
    public void exigirEntidadDeDonacionIndependiente(UUID idDonacionIndependiente) {
        exigir(() -> esEntidadDeDonacionIndependiente(idDonacionIndependiente));
    }

    /** El usuario es el donante o la entidad asignada de la donación independiente. */
    @Transactional(readOnly = true)
    public void exigirParticipanteDeDonacionIndependiente(UUID idDonacionIndependiente) {
        exigir(() -> esDonanteDeDonacionIndependiente(idDonacionIndependiente)
            || esEntidadDeDonacionIndependiente(idDonacionIndependiente));
    }

    /** El usuario es la entidad dueña de la necesidad. */
    @Transactional(readOnly = true)
    public void exigirEntidadDeNecesidad(UUID idNecesidad) {
        exigir(() -> esEntidad(siExiste(() -> gestorNecesidades.obtenerNecesidad(idNecesidad).entidadBeneficiaria().getId())));
    }

    private void exigir(Supplier<Boolean> esSuyo) {
        UsuarioLogueado usuario = usuarioActual.obtener();
        if (usuario != null && (usuario.getRol() == Rol.ADMIN || usuario.getRol() == Rol.SERVICIO)) {
            return;
        }
        if (!esSuyo.get()) {
            throw new SinPermisoException(SIN_PERMISO);
        }
    }

    private boolean esDonanteDeDonacionIndependiente(UUID idDonacionIndependiente) {
        return esDonante(siExiste(() -> gestorDonaciones.buscarDonacionIndependiente(idDonacionIndependiente)
            .getDonacion().getDonante().getId()));
    }

    private boolean esEntidadDeDonacionIndependiente(UUID idDonacionIndependiente) {
        return esEntidad(siExiste(() -> asignacionRepository.buscarPorDonacion(idDonacionIndependiente)
            .map(asignacion -> asignacion.getEntidad().getId())
            .orElse(null)));
    }

    private boolean esDonante(UUID idDonante) {
        return idDonante != null && idDonante.equals(personaActual().map(PersonaUsuarioResponse::idDonante).orElse(null));
    }

    private boolean esEntidad(UUID idEntidad) {
        return idEntidad != null && idEntidad.equals(personaActual().map(PersonaUsuarioResponse::idEntidad).orElse(null));
    }

    private Optional<PersonaUsuarioResponse> personaActual() {
        UsuarioLogueado usuario = usuarioActual.obtener();
        if (usuario == null || usuario.getIdUsuario() == null) {
            return Optional.empty();
        }
        return personas.porUsuario(usuario.getIdUsuario());
    }

    private static UUID siExiste(Supplier<UUID> duenio) {
        try {
            return duenio.get();
        } catch (RuntimeException e) {
            return null;
        }
    }
}
