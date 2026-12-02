package com.donatrack.autenticacion.sesion.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.springframework.web.client.RestClient;

import com.donatrack.autenticacion.config.KeycloakProperties;
import com.donatrack.autenticacion.config.RecuperacionProperties;
import com.donatrack.autenticacion.excepciones.CredencialesInvalidasException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.keycloak.client.HttpKeycloakOidc;
import com.donatrack.autenticacion.keycloak.client.KeycloakAdmin;
import com.donatrack.autenticacion.keycloak.client.KeycloakOidc;
import com.donatrack.autenticacion.keycloak.client.dto.TokensKeycloak;
import com.donatrack.autenticacion.notificaciones.PublicadorNotificaciones;
import com.donatrack.autenticacion.sesion.dto.SesionResponse;
import com.donatrack.autenticacion.usuario.dominio.Rol;
import com.donatrack.autenticacion.usuario.dominio.Usuario;

/** Iniciar sesión con Google: la dirección para ir y el canje del código de la vuelta. */
class GestorSesionesGoogleTest {

    private static final String VUELTA = "http://localhost:8085/login/google/vuelta";

    private final KeycloakOidc oidc = mock(KeycloakOidc.class);
    private final KeycloakAdmin admin = mock(KeycloakAdmin.class);
    private final GestorSesiones gestor = new GestorSesiones(oidc, admin, mock(PublicadorNotificaciones.class),
        new RecuperacionProperties("http://front", Duration.ofMinutes(30)));

    @Test
    void url_vaAKeycloakDelNavegadorYSaltaDirectoAGoogle() {
        String url = oidc(true).urlInicioConGoogle(VUELTA, "abc123");

        assertTrue(url.startsWith("http://localhost:8180/realms/donatrack/protocol/openid-connect/auth?"), url);
        assertTrue(url.contains("client_id=donatrack-app"), url);
        assertTrue(url.contains("kc_idp_hint=google"), url);
        assertTrue(url.contains("state=abc123"), url);
        assertTrue(url.contains("response_type=code"), url);
        assertTrue(url.contains("redirect_uri=http://localhost:8085/login/google/vuelta"), url);
    }

    @Test
    void url_sinGoogleConfigurado_404() {
        assertThrows(NoEncontradoException.class, () -> oidc(false).urlInicioConGoogle(VUELTA, "abc123"));
    }

    @Test
    void primeraVezConGoogle_sinRol_elFrontLePideCompletarElRegistro() {
        when(oidc.canjearCodigo("codigo", VUELTA)).thenReturn(tokens("u-7"));
        when(admin.buscar("u-7")).thenReturn(Optional.of(new Usuario("u-7", "ana@gmail.com", "Ana", "Pérez", null, true, null)));

        SesionResponse sesion = gestor.loginConGoogle("codigo", VUELTA);

        assertEquals("u-7", sesion.idUsuario());
        assertEquals("ana@gmail.com", sesion.email());
        assertNull(sesion.rol());
    }

    @Test
    void cuentaVinculada_entraConSuRol() {
        when(oidc.canjearCodigo("codigo", VUELTA)).thenReturn(tokens("u-8"));
        when(admin.buscar("u-8")).thenReturn(Optional.of(new Usuario("u-8", "ana@gmail.com", "Ana", "Pérez", Rol.DONANTE, true, null)));

        assertEquals("DONANTE", gestor.loginConGoogle("codigo", VUELTA).rol());
    }

    @Test
    void codigoInvalidoOYaUsado_401() {
        when(oidc.canjearCodigo("usado", VUELTA)).thenThrow(new CredencialesInvalidasException("No se pudo iniciar sesión con Google."));

        assertThrows(CredencialesInvalidasException.class, () -> gestor.loginConGoogle("usado", VUELTA));
    }

    private static KeycloakOidc oidc(boolean conGoogle) {
        KeycloakProperties propiedades = new KeycloakProperties("http://keycloak:8080", "donatrack", "servicio-autenticacion",
            "s", "donatrack-app", "s2", "http://localhost:8180", conGoogle ? "id-de-google" : "");
        return new HttpKeycloakOidc(RestClient.builder(), propiedades);
    }

    /** Tokens con un access token cuyo "sub" es el id del usuario (lo único que lee GestorSesiones). */
    private static TokensKeycloak tokens(String idUsuario) {
        Base64.Encoder b64 = Base64.getUrlEncoder().withoutPadding();
        String cuerpo = b64.encodeToString(("{\"sub\":\"" + idUsuario + "\"}").getBytes(StandardCharsets.UTF_8));
        String jwt = b64.encodeToString("{}".getBytes(StandardCharsets.UTF_8)) + "." + cuerpo + ".firma";
        return new TokensKeycloak(jwt, "refresh", 300, 1800);
    }
}
