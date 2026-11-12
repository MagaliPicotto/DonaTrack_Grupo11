package com.donatrack.autenticacion.donante.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donatrack.autenticacion.donaciones.client.ClienteDonaciones;
import com.donatrack.autenticacion.donaciones.dto.PersonaUsuario;
import com.donatrack.autenticacion.donante.dto.AltaDonanteResponse;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

class GestorAltaDonantesTest {

    private final KeycloakAdmin keycloak = mock(KeycloakAdmin.class);
    private final ClienteDonaciones donaciones = mock(ClienteDonaciones.class);
    private final PublicadorNotificaciones notificaciones = mock(PublicadorNotificaciones.class);
    private final GestorAltaDonantes gestor =
        new GestorAltaDonantes(new GestorUsuarios(keycloak), keycloak, donaciones, notificaciones);

    @Test
    void donanteNuevo_creaUsuarioYDonanteYMandaMail() throws Exception {
        JsonNode datos = donante();
        UUID idPersona = UUID.randomUUID();
        when(donaciones.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(keycloak.crearUsuario(any())).thenReturn("u-1");
        when(donaciones.crearDonante(datos, "u-1")).thenReturn(idPersona);

        AltaDonanteResponse respuesta = gestor.dar(datos);

        assertEquals(idPersona, respuesta.idPersona());
        verify(notificaciones).enviarBienvenida(org.mockito.ArgumentMatchers.eq("ana@mail.com"), anyString());
    }

    @Test
    void donanteExistenteSinUsuario_soloLeOtorgaElUsuario() throws Exception {
        UUID idPersona = UUID.randomUUID();
        when(donaciones.buscarPorEmail("ana@mail.com"))
            .thenReturn(Optional.of(new PersonaUsuario(idPersona, null, "HUMANA", idPersona, null)));
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(keycloak.crearUsuario(any())).thenReturn("u-1");

        AltaDonanteResponse respuesta = gestor.dar(donante());

        assertTrue(respuesta.personaExistente());
        verify(donaciones).vincularUsuario(idPersona, "u-1");
        verify(donaciones, never()).crearDonante(any(), anyString());
    }

    @Test
    void donanteQueYaTieneUsuario_409() throws Exception {
        UUID idPersona = UUID.randomUUID();
        when(donaciones.buscarPorEmail("ana@mail.com"))
            .thenReturn(Optional.of(new PersonaUsuario(idPersona, "u-viejo", "HUMANA", idPersona, null)));

        assertThrows(ConflictoException.class, () -> gestor.dar(donante()));
        verify(keycloak, never()).crearUsuario(any());
    }

    @Test
    void siFallaDonaciones_borraElUsuarioYNoMandaMail() throws Exception {
        JsonNode datos = donante();
        when(donaciones.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(keycloak.crearUsuario(any())).thenReturn("u-1");
        when(donaciones.crearDonante(datos, "u-1")).thenThrow(new IllegalArgumentException("datos inválidos"));

        assertThrows(IllegalArgumentException.class, () -> gestor.dar(datos));
        verify(keycloak).eliminarUsuario("u-1");
        verify(notificaciones, never()).enviarBienvenida(anyString(), anyString());
    }

    private static JsonNode donante() throws Exception {
        return new ObjectMapper().readTree("""
            {"tipoPersona":"HUMANA","personaHumana":{"nombre":"Ana","apellido":"Pérez"},
             "personaGenerica":{"contactos":[{"tipo":"MAIL","detalle":"ana@mail.com","esPredeterminado":true}]}}""");
    }
}
