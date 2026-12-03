package com.donatrack.cliente.seguridad;

import java.util.Map;
import java.util.function.Supplier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Cliente de servicio-autenticacion: login, renovación y cierre de sesión, registro y contraseñas. Es la única forma
 * en que el front obtiene tokens: nunca habla con Keycloak directamente.
 */
@Component
public class ClienteAutenticacion {

    private static final Logger log = LoggerFactory.getLogger(ClienteAutenticacion.class);

    private final RestClient restClient;

    public ClienteAutenticacion(RestClient.Builder builder, @Value("${app.autenticacion.url}") String url) {
        this.restClient = builder.clone().baseUrl(url).build();
    }

    public SesionAutenticacion login(String email, String contrasena) {
        return llamar(() -> restClient.post().uri("/login")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("email", email, "contrasena", contrasena))
            .retrieve().body(SesionAutenticacion.class));
    }

    /** Dirección a la que hay que mandar el navegador para iniciar sesión con Google. 404 si no está configurado. */
    public String urlInicioGoogle(String redirectUri, String state) {
        JsonNode respuesta = llamar(() -> restClient.get()
            .uri(u -> u.path("/login/google/url").queryParam("redirectUri", redirectUri).queryParam("state", state).build())
            .retrieve().body(JsonNode.class));
        return respuesta == null ? null : respuesta.path("url").asText(null);
    }

    /** Cambia el código de la vuelta de Google por la sesión. Si rol es null, tiene que completar su registro. */
    public SesionAutenticacion loginGoogle(String codigo, String redirectUri) {
        return llamar(() -> restClient.post().uri("/login/google")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("codigo", codigo, "redirectUri", redirectUri))
            .retrieve().body(SesionAutenticacion.class));
    }

    public SesionAutenticacion refrescar(String refreshToken) {
        return llamar(() -> restClient.post().uri("/refresh")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("refreshToken", refreshToken))
            .retrieve().body(SesionAutenticacion.class));
    }

    /** GET /me: datos del usuario logueado (nombre y apellido, que /login no trae). */
    public JsonNode me(String accessToken) {
        return llamar(() -> restClient.get().uri("/me")
            .headers(h -> h.setBearerAuth(accessToken))
            .retrieve().body(JsonNode.class));
    }

    public void logout(TokensSesion tokens) {
        llamar(() -> restClient.post().uri("/logout")
            .headers(h -> h.setBearerAuth(tokens.accessToken()))
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("refreshToken", tokens.refreshToken()))
            .retrieve().toBodilessEntity());
    }

    public void cambiarContrasena(String accessToken, String actual, String nueva) {
        llamar(() -> restClient.post().uri("/contrasena/cambio")
            .headers(h -> h.setBearerAuth(accessToken))
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("contrasenaActual", actual, "contrasenaNueva", nueva))
            .retrieve().toBodilessEntity());
    }

    public void recuperarContrasena(String email) {
        llamar(() -> restClient.post().uri("/contrasena/recuperacion")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("email", email))
            .retrieve().toBodilessEntity());
    }

    /** Elige la contraseña nueva con el token del link que llegó por mail. 400 si el link no sirve. */
    public void restablecerContrasena(String token, String nueva) {
        llamar(() -> restClient.post().uri("/contrasena/restablecimiento")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("token", token, "contrasenaNueva", nueva))
            .retrieve().toBodilessEntity());
    }

    private static <T> T llamar(Supplier<T> pedido) {
        try {
            return pedido.get();
        } catch (RestClientResponseException e) {
            int estado = e.getStatusCode().value();
            if (estado >= 500) {
                log.warn("Falló la llamada a autenticación: respondió {}", estado);
            } else {
                log.debug("Autenticación rechazó el pedido: respondió {}", estado);
            }
            throw new ErrorServicioException(estado, detalle(e));
        } catch (RestClientException e) {
            log.warn("Falló la llamada a autenticación: sin respuesta ({})", e.getClass().getSimpleName());
            throw new ErrorServicioException(503, "El servicio de autenticación no está disponible. Probá de nuevo en unos minutos.");
        }
    }

    static String detalle(RestClientResponseException e) {
        try {
            JsonNode cuerpo = e.getResponseBodyAs(JsonNode.class);
            if (cuerpo != null && cuerpo.hasNonNull("detail")) {
                return cuerpo.get("detail").asText();
            }
        } catch (RuntimeException ignorada) {
            // El cuerpo no era JSON.
        }
        return "Ocurrió un error (" + e.getStatusCode().value() + "). Probá de nuevo.";
    }
}
