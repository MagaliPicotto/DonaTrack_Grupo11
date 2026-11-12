package com.broker.broker.seguridad;

import java.util.Arrays;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Component;

/**
 * Chequeos de propiedad para {@code @PreAuthorize}: el seguimiento de una entrega solo lo ven el donante de la
 * donación y la entidad a la que se asignó. Los datos los da el servicio de donaciones.
 */
@Component("autorizacion")
public class Autorizacion {

    private final ClienteDonaciones donaciones;

    public Autorizacion(ClienteDonaciones donaciones) {
        this.donaciones = donaciones;
    }

    /** El usuario es el donante o la entidad asignada de la donación. */
    public boolean participaDe(String idDonacion) {
        return participaDeTodas(idDonacion);
    }

    /** El usuario participa de todas las donaciones (ids separados por coma). */
    public boolean participaDeTodas(String idsDonacion) {
        UsuarioAutenticado usuario = UsuarioActual.obtener();
        if (idsDonacion == null || idsDonacion.isBlank() || usuario == null || usuario.idUsuario() == null) {
            return false;
        }
        List<UUID> ids;
        try {
            ids = Arrays.stream(idsDonacion.split(",")).map(String::trim).filter(s -> !s.isEmpty())
                .map(UUID::fromString).toList();
        } catch (IllegalArgumentException e) {
            return false;
        }
        PersonaDeUsuario persona = donaciones.personaDe(usuario.idUsuario()).orElse(null);
        if (persona == null || ids.isEmpty()) {
            return false;
        }
        return ids.stream().allMatch(id -> donaciones.participantes(id)
            .map(d -> coincide(d.idDonante(), persona.idDonante()) || coincide(d.idEntidad(), persona.idEntidad()))
            .orElse(false));
    }

    private static boolean coincide(UUID deLaDonacion, UUID delUsuario) {
        return deLaDonacion != null && deLaDonacion.equals(delUsuario);
    }
}
