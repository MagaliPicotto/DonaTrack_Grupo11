package com.donatrack.autenticacion.sesion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.Duration;
import java.time.Instant;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.donatrack.autenticacion.config.RecuperacionProperties;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.KeycloakOidc;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.usuario.dominio.PedidoRecuperacion;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.dominio.Usuario;

class GestorSesionesRecuperacionTest {

    private static final String ID = "0b9a6d3e-6f4c-4f7e-9d61-2c1a8f0e5b11";
    private static final String URL = "http://front/restablecer-contrasena";

    private final KeycloakAdmin keycloak = mock(KeycloakAdmin.class);
    private final PublicadorNotificaciones notificaciones = mock(PublicadorNotificaciones.class);
    private final GestorSesiones gestor = new GestorSesiones(mock(KeycloakOidc.class), keycloak, notificaciones,
        new RecuperacionProperties(URL, Duration.ofMinutes(30)));

    @Test
    void recuperar_guardaElHashYMandaElLinkSinCambiarLaContrasena() {
        String token = pedirRecuperacion(usuario(true, false));

        assertTrue(token.startsWith(ID + "."));
        verify(keycloak, never()).cambiarContrasena(anyString(), anyString());
        verify(keycloak, never()).marcarCambioDeContrasena(anyString(), eq(true));
    }

    @Test
    void recuperar_emailSinUsuarioActivo_noHaceNada() {
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.of(usuario(false, false)));

        gestor.recuperarContrasena("ana@mail.com");

        verify(keycloak, never()).guardarPedidoRecuperacion(anyString(), any());
        verify(notificaciones, never()).enviarRecuperacion(anyString(), anyString(), any());
    }

    @Test
    void restablecer_conElTokenDelMail_cambiaLaContrasenaYBorraElPedido() {
        Usuario usuario = usuario(true, true);
        String token = pedirRecuperacion(usuario);
        when(keycloak.buscar(ID)).thenReturn(Optional.of(usuario));

        gestor.restablecerContrasena(token, "NuevaClave123");

        verify(keycloak).cambiarContrasena(ID, "NuevaClave123");
        verify(keycloak).borrarPedidoRecuperacion(ID);
        verify(keycloak).marcarCambioDeContrasena(ID, false);
    }

    @Test
    void restablecer_conOtroSecreto_falla() {
        Usuario usuario = usuario(true, false);
        pedirRecuperacion(usuario);
        when(keycloak.buscar(ID)).thenReturn(Optional.of(usuario));

        assertLinkInvalido(ID + ".otro-secreto");
    }

    @Test
    void restablecer_sinPedidoPendiente_falla() {
        when(keycloak.pedidoRecuperacion(ID)).thenReturn(Optional.empty());
        when(keycloak.buscar(ID)).thenReturn(Optional.of(usuario(true, false)));

        assertLinkInvalido(ID + ".cualquiera");
    }

    @Test
    void restablecer_conTokenMalFormado_fallaSinConsultarKeycloak() {
        assertLinkInvalido("sin-punto");
        assertLinkInvalido("../users.secreto");
        verify(keycloak, never()).pedidoRecuperacion(anyString());
    }

    @Test
    void pedido_vencido_noAceptaElSecreto() {
        Instant ahora = Instant.now();
        PedidoRecuperacion pedido = PedidoRecuperacion.para("secreto", ahora.minusSeconds(1));

        assertEquals(false, pedido.acepta("secreto", ahora));
        assertEquals(true, PedidoRecuperacion.para("secreto", ahora.plusSeconds(60)).acepta("secreto", ahora));
    }

    /** Pide la recuperación y devuelve el token del link; deja a Keycloak devolviendo el pedido guardado. */
    private String pedirRecuperacion(Usuario usuario) {
        when(keycloak.buscarPorEmail("ana@mail.com")).thenReturn(Optional.of(usuario));
        gestor.recuperarContrasena("ana@mail.com");

        ArgumentCaptor<PedidoRecuperacion> pedido = ArgumentCaptor.forClass(PedidoRecuperacion.class);
        verify(keycloak).guardarPedidoRecuperacion(eq(ID), pedido.capture());
        ArgumentCaptor<String> link = ArgumentCaptor.forClass(String.class);
        verify(notificaciones).enviarRecuperacion(eq("ana@mail.com"), link.capture(), eq(Duration.ofMinutes(30)));
        when(keycloak.pedidoRecuperacion(ID)).thenReturn(Optional.of(pedido.getValue()));

        assertTrue(link.getValue().startsWith(URL + "?token="));
        return link.getValue().substring((URL + "?token=").length());
    }

    private void assertLinkInvalido(String token) {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
            () -> gestor.restablecerContrasena(token, "NuevaClave123"));
        assertEquals(GestorSesiones.LINK_INVALIDO, error.getMessage());
        verify(keycloak, never()).cambiarContrasena(anyString(), anyString());
    }

    private static Usuario usuario(boolean activo, boolean debeCambiar) {
        return new Usuario(ID, "ana@mail.com", "Ana", "Perez", Rol.DONANTE, activo, null, debeCambiar);
    }
}
