package com.donatrack.incentivos.autorizacion.service;

import java.util.UUID;

import org.springframework.stereotype.Component;

import com.donatrack.incentivos.autorizacion.dominio.Rol;
import com.donatrack.incentivos.autorizacion.dominio.UsuarioLogueado;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.excepciones.SinPermisoException;

/**
 * Chequeo de propiedad ("¿es tuyo?") de los endpoints por persona: un admin u otro servicio pasan; cualquier otro
 * usuario solo puede operar sobre su propia persona (la que donaciones tiene vinculada a su usuario).
 */
@Component
public class VerificadorPropiedad {

    private static final String SIN_PERMISO = "No tenés permiso para realizar esta operación.";

    private final GestorUsuarioActual gestorUsuarioActual;
    private final ClienteServicioDonaciones clienteDonaciones;

    public VerificadorPropiedad(GestorUsuarioActual gestorUsuarioActual, ClienteServicioDonaciones clienteDonaciones) {
        this.gestorUsuarioActual = gestorUsuarioActual;
        this.clienteDonaciones = clienteDonaciones;
    }

    /** SinPermisoException (403) si el usuario logueado no es admin, ni servicio, ni la persona idPersona. */
    public void exigirPersona(UUID idPersona) {
        UsuarioLogueado usuario = gestorUsuarioActual.obtener();
        if (usuario != null && (usuario.getRol() == Rol.ADMIN || usuario.getRol() == Rol.SERVICIO)) {
            return;
        }
        if (idPersona == null || usuario == null || usuario.getIdUsuario() == null) {
            throw new SinPermisoException(SIN_PERMISO);
        }
        boolean esSuya = clienteDonaciones.obtenerPersonaDeUsuario(usuario.getIdUsuario())
            .map(persona -> idPersona.equals(persona.idPersona()) || idPersona.equals(persona.idDonante()))
            .orElse(false);
        if (!esSuya) {
            throw new SinPermisoException(SIN_PERMISO);
        }
    }
}
