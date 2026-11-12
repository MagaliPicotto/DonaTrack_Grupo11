package com.donatrack.autenticacion.registro.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donatrack.autenticacion.donaciones.client.ClienteDonaciones;
import com.donatrack.autenticacion.donaciones.dto.PersonaUsuario;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.registro.dto.RegistroRequest;
import com.donatrack.autenticacion.registro.dto.RegistroResponse;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.service.GestorUsuarios;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

class GestorRegistroTest {

    private final GestorUsuarios gestorUsuarios = mock(GestorUsuarios.class);
    private final ClienteDonaciones donaciones = mock(ClienteDonaciones.class);
    private final GestorRegistro gestor = new GestorRegistro(gestorUsuarios, donaciones);

    @Test
    void registraUsuarioYDonanteVinculados() throws Exception {
        JsonNode datos = donante("ana@mail.com");
        UUID idPersona = UUID.randomUUID();
        when(donaciones.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(gestorUsuarios.crear(any(), eq(Rol.DONANTE))).thenReturn("u-1");
        when(donaciones.crearDonante(datos, "u-1")).thenReturn(idPersona);

        RegistroResponse respuesta = gestor.registrar(new RegistroRequest(Rol.DONANTE, "UnaClave123", datos));

        assertEquals("u-1", respuesta.idUsuario());
        assertEquals(idPersona, respuesta.idPersona());
    }

    @Test
    void siDonacionesRechaza_borraElUsuario() throws Exception {
        JsonNode datos = donante("ana@mail.com");
        when(donaciones.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(gestorUsuarios.crear(any(), eq(Rol.DONANTE))).thenReturn("u-1");
        when(donaciones.crearDonante(datos, "u-1")).thenThrow(new IllegalArgumentException("DNI repetido"));

        assertThrows(IllegalArgumentException.class,
            () -> gestor.registrar(new RegistroRequest(Rol.DONANTE, "UnaClave123", datos)));
        verify(gestorUsuarios).eliminarSinFallar("u-1");
    }

    @Test
    void emailYaCargadoEnDonaciones_409SinCrearUsuario() throws Exception {
        JsonNode datos = donante("ana@mail.com");
        when(donaciones.buscarPorEmail("ana@mail.com")).thenReturn(Optional.of(
            new PersonaUsuario(UUID.randomUUID(), null, "HUMANA", UUID.randomUUID(), null)));

        assertThrows(ConflictoException.class,
            () -> gestor.registrar(new RegistroRequest(Rol.DONANTE, "UnaClave123", datos)));
        verify(gestorUsuarios, never()).crear(any(), any());
    }

    @Test
    void comoAdmin_400() throws Exception {
        assertThrows(IllegalArgumentException.class,
            () -> gestor.registrar(new RegistroRequest(Rol.ADMIN, "UnaClave123", donante("a@b.com"))));
    }

    @Test
    void sinContactoMail_400() throws Exception {
        JsonNode datos = new ObjectMapper().readTree("""
            {"tipoPersona":"HUMANA","personaHumana":{"nombre":"Ana"},"personaGenerica":{"contactos":[]}}""");

        assertThrows(IllegalArgumentException.class,
            () -> gestor.registrar(new RegistroRequest(Rol.DONANTE, "UnaClave123", datos)));
    }

    private static JsonNode donante(String email) throws Exception {
        return new ObjectMapper().readTree("""
            {"tipoPersona":"HUMANA","personaHumana":{"nombre":"Ana","apellido":"Pérez"},
             "personaGenerica":{"contactos":[{"tipo":"MAIL","detalle":"%s","esPredeterminado":true}]}}""".formatted(email));
    }
}
