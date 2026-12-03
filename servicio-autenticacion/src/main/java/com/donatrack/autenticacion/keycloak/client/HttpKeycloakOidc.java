package com.donatrack.autenticacion.keycloak.client;

import java.util.List;

import org.springframework.web.util.UriComponentsBuilder;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.donatrack.autenticacion.config.KeycloakProperties;
import com.donatrack.autenticacion.excepciones.CredencialesInvalidasException;
import com.donatrack.autenticacion.excepciones.NoEncontradoException;
import com.donatrack.autenticacion.excepciones.ServicioExternoException;
import com.donatrack.autenticacion.keycloak.client.dto.Introspeccion;
import com.donatrack.autenticacion.keycloak.client.dto.TokensKeycloak;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/** Implementación HTTP de {@link KeycloakOidc} sobre /realms/{realm}/protocol/openid-connect. */
@Component
public class HttpKeycloakOidc implements KeycloakOidc {

    private static final Logger log = LoggerFactory.getLogger(HttpKeycloakOidc.class);

    private static final String BASE = "/realms/{realm}/protocol/openid-connect";

    private final RestClient restClient;
    private final KeycloakProperties propiedades;

    public HttpKeycloakOidc(RestClient.Builder builder, KeycloakProperties propiedades) {
        this.restClient = builder.baseUrl(propiedades.url()).build();
        this.propiedades = propiedades;
    }

    @Override
    public TokensKeycloak login(String email, String contrasena) {
        MultiValueMap<String, String> formulario = formularioCliente();
        formulario.add("grant_type", "password");
        formulario.add("username", email);
        formulario.add("password", contrasena);
        formulario.add("scope", "openid");
        return pedirTokens(formulario, "Email o contraseña incorrectos.");
    }

    @Override
    public String urlInicioConGoogle(String redirectUri, String state) {
        if (!propiedades.googleConfigurado()) {
            throw new NoEncontradoException("El inicio de sesión con Google no está configurado.");
        }
        return UriComponentsBuilder.fromUriString(propiedades.urlPublica())
            .path("/realms/{realm}/protocol/openid-connect/auth")
            .queryParam("client_id", propiedades.loginClientId())
            .queryParam("redirect_uri", redirectUri)
            .queryParam("response_type", "code")
            .queryParam("scope", "openid email profile")
            .queryParam("state", state)
            // Va directo a Google, sin mostrar la pantalla de login de Keycloak.
            .queryParam("kc_idp_hint", "google")
            .encode()
            .buildAndExpand(propiedades.realm())
            .toUriString();
    }

    @Override
    public TokensKeycloak canjearCodigo(String codigo, String redirectUri) {
        MultiValueMap<String, String> formulario = formularioCliente();
        formulario.add("grant_type", "authorization_code");
        formulario.add("code", codigo);
        formulario.add("redirect_uri", redirectUri);
        return pedirTokens(formulario, "No se pudo iniciar sesión con Google. Probá de nuevo.");
    }

    @Override
    public TokensKeycloak refrescar(String refreshToken) {
        MultiValueMap<String, String> formulario = formularioCliente();
        formulario.add("grant_type", "refresh_token");
        formulario.add("refresh_token", refreshToken);
        return pedirTokens(formulario, "La sesión venció o fue cerrada. Volvé a iniciar sesión.");
    }

    @Override
    public void logout(String refreshToken) {
        MultiValueMap<String, String> formulario = formularioCliente();
        formulario.add("refresh_token", refreshToken);
        try {
            restClient.post()
                .uri(BASE + "/logout", propiedades.realm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formulario)
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            // Refresh token inválido o sesión ya cerrada: para quien hace logout el resultado es el mismo.
            throw new CredencialesInvalidasException("La sesión ya estaba cerrada o el refresh token es inválido.");
        } catch (RestClientException e) {
            log.error("Keycloak no respondió al cerrar sesión: {}", e.getClass().getSimpleName());
            throw new ServicioExternoException("No se pudo cerrar la sesión en Keycloak", e);
        }
    }

    @Override
    public Introspeccion introspeccionar(String accessToken) {
        MultiValueMap<String, String> formulario = formularioCliente();
        formulario.add("token", accessToken);
        formulario.add("token_type_hint", "access_token");
        try {
            RespuestaIntrospeccion respuesta = restClient.post()
                .uri(BASE + "/token/introspect", propiedades.realm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formulario)
                .retrieve()
                .body(RespuestaIntrospeccion.class);
            if (respuesta == null || !respuesta.active()) {
                return Introspeccion.inactivo();
            }
            List<String> roles = respuesta.realmAccess() == null || respuesta.realmAccess().roles() == null
                ? List.of()
                : respuesta.realmAccess().roles();
            return new Introspeccion(true, respuesta.sub(), respuesta.email(), roles);
        } catch (RestClientException e) {
            log.error("Keycloak no respondió a la introspección de token: {}", e.getClass().getSimpleName());
            throw new ServicioExternoException("No se pudo validar el token con Keycloak", e);
        }
    }

    private TokensKeycloak pedirTokens(MultiValueMap<String, String> formulario, String mensajeRechazo) {
        try {
            RespuestaToken respuesta = restClient.post()
                .uri(BASE + "/token", propiedades.realm())
                .contentType(MediaType.APPLICATION_FORM_URLENCODED)
                .body(formulario)
                .retrieve()
                .body(RespuestaToken.class);
            if (respuesta == null || respuesta.accessToken() == null) {
                throw new ServicioExternoException("Keycloak no devolvió un token", null);
            }
            return new TokensKeycloak(respuesta.accessToken(), respuesta.refreshToken(), respuesta.expiresIn(),
                respuesta.refreshExpiresIn());
        } catch (HttpClientErrorException.BadRequest | HttpClientErrorException.Unauthorized e) {
            // invalid_grant: credenciales incorrectas, usuario deshabilitado o refresh token vencido/revocado.
            throw new CredencialesInvalidasException(mensajeRechazo);
        } catch (RestClientException e) {
            log.error("Keycloak no respondió al pedir tokens: {}", e.getClass().getSimpleName());
            throw new ServicioExternoException("No se pudo obtener un token de Keycloak", e);
        }
    }

    private MultiValueMap<String, String> formularioCliente() {
        MultiValueMap<String, String> formulario = new LinkedMultiValueMap<>();
        formulario.add("client_id", propiedades.loginClientId());
        formulario.add("client_secret", propiedades.loginClientSecret());
        return formulario;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RespuestaToken(
        @JsonProperty("access_token") String accessToken,
        @JsonProperty("refresh_token") String refreshToken,
        @JsonProperty("expires_in") long expiresIn,
        @JsonProperty("refresh_expires_in") long refreshExpiresIn
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record RespuestaIntrospeccion(
        boolean active,
        String sub,
        String email,
        @JsonProperty("realm_access") AccesoRealm realmAccess
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    private record AccesoRealm(List<String> roles) {
    }
}
