package com.broker.broker.autorizacion.service;

import java.util.Arrays;
import java.util.Collection;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

import com.broker.broker.autorizacion.client.ClienteDonaciones;
import com.broker.broker.autorizacion.dto.PersonaDeUsuario;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.autorizacion.models.UsuarioLogueado;
import com.broker.broker.excepciones.SinPermisoException;

/**
 * Chequeos de propiedad que no entran en {@code @Roles}: el seguimiento de una entrega solo lo ven el donante de la
 * donación y la entidad a la que se asignó (además de admins y otros servicios). Los datos los da donaciones.
 */
@Component
public class VerificadorPropiedad {

    private static final String SIN_PERMISO = "No tenés permiso para ver el seguimiento de esas donaciones.";

    private final GestorUsuarioActual gestorUsuarioActual;
    private final ClienteDonaciones donaciones;

    public VerificadorPropiedad(GestorUsuarioActual gestorUsuarioActual, ClienteDonaciones donaciones) {
        this.gestorUsuarioActual = gestorUsuarioActual;
        this.donaciones = donaciones;
    }

    /** Igual que {@link #exigirParticipaDeTodas(Collection)} con ids separados por coma. Ids inválidos → 403. */
    public void exigirParticipaDeTodas(String idsDonacion) {
        if (esAdminOServicio()) {
            return;
        }
        List<UUID> ids;
        try {
            ids = idsDonacion == null ? List.of() : Arrays.stream(idsDonacion.split(","))
                .map(String::trim).filter(s -> !s.isEmpty()).map(UUID::fromString).toList();
        } catch (IllegalArgumentException e) {
            throw new SinPermisoException(SIN_PERMISO);
        }
        exigirParticipaDeTodas(ids);
    }

    /**
     * Admin o servicio: pasa. Si no, el usuario tiene que ser el donante o la entidad asignada de TODAS las
     * donaciones; si no lo es (o no se puede saber) lanza SinPermisoException (403).
     */
    public void exigirParticipaDeTodas(Collection<UUID> idsDonacion) {
        if (esAdminOServicio()) {
            return;
        }
        UsuarioLogueado usuario = gestorUsuarioActual.obtener();
        if (usuario == null || usuario.getIdUsuario() == null || idsDonacion == null || idsDonacion.isEmpty()) {
            throw new SinPermisoException(SIN_PERMISO);
        }
        PersonaDeUsuario persona = donaciones.personaDe(usuario.getIdUsuario())
            .orElseThrow(() -> new SinPermisoException(SIN_PERMISO));
        boolean participaDeTodas = idsDonacion.stream().allMatch(id -> donaciones.participantes(id)
            .map(d -> coincide(d.idDonante(), persona.idDonante()) || coincide(d.idEntidad(), persona.idEntidad()))
            .orElse(false));
        if (!participaDeTodas) {
            throw new SinPermisoException(SIN_PERMISO);
        }
    }

    private boolean esAdminOServicio() {
        UsuarioLogueado usuario = gestorUsuarioActual.obtener();
        return usuario != null && (usuario.getRol() == Rol.ADMIN || usuario.getRol() == Rol.SERVICIO);
    }

    private static boolean coincide(UUID deLaDonacion, UUID delUsuario) {
        return deLaDonacion != null && deLaDonacion.equals(delUsuario);
    }
}
