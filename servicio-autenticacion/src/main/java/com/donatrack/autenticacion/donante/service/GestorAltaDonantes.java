package com.donatrack.autenticacion.donante.service;

import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donatrack.autenticacion.donaciones.client.ClienteDonaciones;
import com.donatrack.autenticacion.donaciones.dto.DatosPersona;
import com.donatrack.autenticacion.donaciones.dto.PersonaUsuario;
import com.donatrack.autenticacion.donante.dto.AltaDonanteResponse;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;
import com.donatrack.autenticacion.usuario.service.UsuarioCreado;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Alta de un donante por una persona administradora en el depósito (R15). La persona donante no elige contraseña:
 * recibe una temporal por mail y la cambia en su primer ingreso.
 * <ul>
 *   <li>Si el email no está en donaciones: crea usuario y donante.</li>
 *   <li>Si ya hay un donante con ese email sin usuario (cargado antes del login): solo le otorga el usuario.</li>
 *   <li>Si ya tiene usuario, o el email es de una entidad beneficiaria: 409.</li>
 * </ul>
 */
@Service
public class GestorAltaDonantes {

    private final GestorUsuarios gestorUsuarios;
    private final KeycloakAdmin keycloak;
    private final ClienteDonaciones donaciones;
    private final PublicadorNotificaciones notificaciones;

    public GestorAltaDonantes(GestorUsuarios gestorUsuarios, KeycloakAdmin keycloak, ClienteDonaciones donaciones,
            PublicadorNotificaciones notificaciones) {
        this.gestorUsuarios = gestorUsuarios;
        this.keycloak = keycloak;
        this.donaciones = donaciones;
        this.notificaciones = notificaciones;
    }

    public AltaDonanteResponse dar(JsonNode datos) {
        DatosPersona persona = DatosPersona.deDonante(datos);
        Optional<PersonaUsuario> existente = donaciones.buscarPorEmail(persona.email());

        if (existente.isPresent()) {
            PersonaUsuario actual = existente.get();
            if (actual.tieneUsuario()) {
                throw new ConflictoException("El donante con email " + persona.email() + " ya tiene usuario.");
            }
            if (!actual.esDonante()) {
                throw new ConflictoException("El email " + persona.email() + " pertenece a una persona que no es donante.");
            }
        }
        if (keycloak.buscarPorEmail(persona.email()).isPresent()) {
            throw new ConflictoException("Ya existe un usuario con el email " + persona.email());
        }

        UsuarioCreado usuario = gestorUsuarios.crearConContrasenaTemporal(
            persona.email(), persona.nombre(), persona.apellido(), Rol.DONANTE);
        UUID idPersona;
        try {
            if (existente.isPresent()) {
                idPersona = existente.get().idPersona();
                donaciones.vincularUsuario(idPersona, usuario.idUsuario());
            } else {
                idPersona = donaciones.crearDonante(datos, usuario.idUsuario());
            }
        } catch (RuntimeException e) {
            gestorUsuarios.eliminarSinFallar(usuario.idUsuario());
            throw e;
        }
        notificaciones.enviarBienvenida(usuario.email(), usuario.contrasenaTemporal());
        return new AltaDonanteResponse(idPersona, usuario.idUsuario(), usuario.email(), existente.isPresent());
    }
}
