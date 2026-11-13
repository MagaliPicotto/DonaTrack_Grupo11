package com.donatrack.autenticacion.registro.service;

import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.donaciones.client.ClienteDonaciones;
import com.donatrack.autenticacion.donaciones.dto.DatosPersona;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.keycloak.client.dto.NuevoUsuario;
import com.donatrack.autenticacion.registro.dto.RegistroRequest;
import com.donatrack.autenticacion.registro.dto.RegistroResponse;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;

/**
 * Registro público (R3): crea el usuario en Keycloak y la persona (donante o entidad) en donaciones, vinculada al
 * usuario. Si donaciones rechaza el alta, se borra el usuario para no dejar uno sin persona.
 */
@Service
public class GestorRegistro {

    private final GestorUsuarios gestorUsuarios;
    private final ClienteDonaciones donaciones;

    public GestorRegistro(GestorUsuarios gestorUsuarios, ClienteDonaciones donaciones) {
        this.gestorUsuarios = gestorUsuarios;
        this.donaciones = donaciones;
    }

    public RegistroResponse registrar(RegistroRequest pedido) {
        Rol tipo = pedido.tipo();
        if (!tipo.permiteRegistro()) {
            throw new IllegalArgumentException("Solo se puede registrar como DONANTE o ENTIDAD_BENEFICIARIA.");
        }
        DatosPersona persona = tipo == Rol.DONANTE
            ? DatosPersona.deDonante(pedido.datos())
            : DatosPersona.deEntidad(pedido.datos());

        // Una persona cargada antes (por un admin o un CSV) no se puede "reclamar" registrándose con su email:
        // cualquiera que lo conociera se quedaría con la cuenta.
        if (donaciones.buscarPorEmail(persona.email()).isPresent()) {
            throw new ConflictoException("Ya hay una persona registrada con el email " + persona.email()
                + ". Si es tuya, usá \"olvidé mi contraseña\" o pedile a una persona administradora que te dé acceso.");
        }

        String idUsuario = gestorUsuarios.crear(
            new NuevoUsuario(persona.email(), persona.nombre(), persona.apellido(), pedido.contrasena()), tipo);
        try {
            if (tipo == Rol.DONANTE) {
                UUID idPersona = donaciones.crearDonante(pedido.datos(), idUsuario);
                return new RegistroResponse(idUsuario, persona.email(), tipo, idPersona, null);
            }
            UUID idEntidad = donaciones.crearEntidad(pedido.datos(), idUsuario);
            return new RegistroResponse(idUsuario, persona.email(), tipo, null, idEntidad);
        } catch (RuntimeException e) {
            gestorUsuarios.eliminarSinFallar(idUsuario);
            throw e;
        }
    }
}
