package com.donatrack.autenticacion.usuario.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.dominio.Usuario;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.usuario.dto.AltaUsuarioLote;
import com.donatrack.autenticacion.usuario.dto.AltaUsuarioRequest;
import com.donatrack.autenticacion.usuario.dto.AltaUsuarioResponse;
import com.donatrack.autenticacion.usuario.dto.ResultadoAltaLote;

class GestorUsuariosInternosTest {

    private final KeycloakAdmin keycloak = mock(KeycloakAdmin.class);
    private final PublicadorNotificaciones notificaciones = mock(PublicadorNotificaciones.class);
    private final GestorUsuariosInternos gestor =
        new GestorUsuariosInternos(keycloak, new GestorUsuarios(keycloak), notificaciones);

    @Test
    void alta_conContrasena_laUsaYNoMandaMail() {
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(keycloak.crearUsuario(any())).thenReturn("u-1");

        AltaUsuarioResponse respuesta =
            gestor.crear(new AltaUsuarioRequest("ana@mail.com", "Ana", "Perez", Rol.DONANTE, "UnaClave123"));

        assertEquals("u-1", respuesta.idUsuario());
        verify(keycloak).crearUsuario(org.mockito.ArgumentMatchers.argThat(
            u -> "UnaClave123".equals(u.contrasena()) && !u.debeCambiarContrasena()));
        verify(notificaciones, never()).enviarBienvenida(anyString(), anyString());
    }

    @Test
    void alta_sinContrasena_generaTemporalYMandaMail() {
        when(keycloak.buscarPorEmail("comedor@mail.com")).thenReturn(Optional.empty());
        when(keycloak.crearUsuario(any())).thenReturn("u-2");

        AltaUsuarioResponse respuesta = gestor.crear(
            new AltaUsuarioRequest("comedor@mail.com", "Comedor", null, Rol.ENTIDAD_BENEFICIARIA, null));

        assertEquals("u-2", respuesta.idUsuario());
        verify(keycloak).crearUsuario(org.mockito.ArgumentMatchers.argThat(u -> u.debeCambiarContrasena()));
        verify(notificaciones).enviarBienvenida(org.mockito.ArgumentMatchers.eq("comedor@mail.com"), anyString());
    }

    @Test
    void alta_emailQueYaTieneUsuario_409() {
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.of(
            new Usuario("u-9", "ana@mail.com", "Ana", "", Rol.DONANTE, true, null)));

        org.junit.jupiter.api.Assertions.assertThrows(ConflictoException.class,
            () -> gestor.crear(new AltaUsuarioRequest("ana@mail.com", "Ana", "Perez", Rol.DONANTE, "UnaClave123")));
        verify(keycloak, never()).crearUsuario(any());
    }

    @Test
    void alta_comoAdmin_400() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
            () -> gestor.crear(new AltaUsuarioRequest("x@mail.com", "X", "Y", Rol.ADMIN, "UnaClave123")));
    }

    @Test
    void lote_creaUsuarioConContrasenaTemporalYMandaMail() {
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.empty());
        when(keycloak.crearUsuario(any())).thenReturn("u-1");

        ResultadoAltaLote resultado = gestor.darUsuarios(List.of(alta("ana@mail.com", Rol.DONANTE))).get(0);

        assertEquals("u-1", resultado.idUsuario());
        assertTrue(resultado.creado());
        verify(keycloak).crearUsuario(org.mockito.ArgumentMatchers.argThat(u -> u.debeCambiarContrasena()));
        verify(notificaciones).enviarBienvenida(org.mockito.ArgumentMatchers.eq("ana@mail.com"), anyString());
    }

    @Test
    void lote_esIdempotente_siYaExisteDevuelveSuIdSinMail() {
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.of(
            new Usuario("u-9", "ana@mail.com", "Ana", "", Rol.DONANTE, true, null)));

        ResultadoAltaLote resultado = gestor.darUsuarios(List.of(alta("ana@mail.com", Rol.DONANTE))).get(0);

        assertEquals("u-9", resultado.idUsuario());
        assertFalse(resultado.creado());
        verify(keycloak, never()).crearUsuario(any());
        verify(notificaciones, never()).enviarBienvenida(anyString(), anyString());
    }

    @Test
    void lote_unErrorNoCortaElResto() {
        when(keycloak.buscarPorEmail("mal@mail.com")).thenThrow(new RuntimeException("caído"));
        when(keycloak.buscarPorEmail("bien@mail.com")).thenReturn(Optional.empty());
        when(keycloak.crearUsuario(any())).thenReturn("u-2");

        List<ResultadoAltaLote> resultados = gestor.darUsuarios(List.of(
            alta("mal@mail.com", Rol.DONANTE), alta("bien@mail.com", Rol.DONANTE)));

        assertNull(resultados.get(0).idUsuario());
        assertNotNull(resultados.get(0).error());
        assertEquals("u-2", resultados.get(1).idUsuario());
    }

    @Test
    void lote_rechazaRolesQueNoSonDePersonas() {
        ResultadoAltaLote resultado = gestor.darUsuarios(List.of(alta("x@mail.com", Rol.ADMIN))).get(0);

        assertNull(resultado.idUsuario());
        verify(keycloak, never()).crearUsuario(any());
    }

    private static AltaUsuarioLote alta(String email, Rol rol) {
        return new AltaUsuarioLote(UUID.randomUUID(), email, "Ana", "", rol);
    }

    @Test
    void asignarRol_usuarioSinRol_leDaElRol() {
        when(keycloak.buscar("u-9")).thenReturn(Optional.of(
            new Usuario("u-9", "ana@gmail.com", "Ana", "Perez", null, true, null)));

        gestor.asignarRolDeRegistro("u-9", Rol.ENTIDAD_BENEFICIARIA);

        verify(keycloak).asignarRol("u-9", Rol.ENTIDAD_BENEFICIARIA);
    }

    @Test
    void asignarRol_yaTieneEseRol_noHaceNada() {
        when(keycloak.buscar("u-9")).thenReturn(Optional.of(
            new Usuario("u-9", "ana@gmail.com", "Ana", "Perez", Rol.DONANTE, true, null)));

        gestor.asignarRolDeRegistro("u-9", Rol.DONANTE);

        verify(keycloak, never()).asignarRol(anyString(), any());
    }

    @Test
    void asignarRol_yaTieneOtroRol_409() {
        when(keycloak.buscar("u-9")).thenReturn(Optional.of(
            new Usuario("u-9", "ana@gmail.com", "Ana", "Perez", Rol.ADMIN, true, null)));

        assertThrows(ConflictoException.class, () -> gestor.asignarRolDeRegistro("u-9", Rol.DONANTE));
        verify(keycloak, never()).asignarRol(anyString(), any());
    }

    @Test
    void asignarRol_adminOChofer_400() {
        assertThrows(IllegalArgumentException.class, () -> gestor.asignarRolDeRegistro("u-9", Rol.ADMIN));
        assertThrows(IllegalArgumentException.class, () -> gestor.asignarRolDeRegistro("u-9", Rol.CHOFER));
        verify(keycloak, never()).asignarRol(anyString(), any());
    }

    @Test
    void habilitar_usuarioDadoDeBaja_loVuelveAHabilitar() {
        when(keycloak.buscar("u-9")).thenReturn(Optional.of(
            new Usuario("u-9", "ana@mail.com", "Ana", "Perez", Rol.DONANTE, false, null)));

        gestor.habilitar("u-9");

        verify(keycloak).habilitar("u-9");
    }

    @Test
    void habilitar_usuarioYaActivo_noHaceNada() {
        when(keycloak.buscar("u-9")).thenReturn(Optional.of(
            new Usuario("u-9", "ana@mail.com", "Ana", "Perez", Rol.DONANTE, true, null)));

        gestor.habilitar("u-9");

        verify(keycloak, never()).habilitar("u-9");
    }
}
