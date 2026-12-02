package com.donatrack.cliente.seguridad;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Login del formulario: valida email y contraseña contra servicio-autenticacion, guarda los tokens en el usuario de
 * la sesión y busca en donaciones los ids de su persona (donante o entidad).
 */
@Component
public class ProveedorAutenticacionDonaTrack implements AuthenticationProvider {

    private static final Logger log = LoggerFactory.getLogger(ProveedorAutenticacionDonaTrack.class);

    private final ClienteAutenticacion autenticacion;
    private final RestClient donaciones;

    public ProveedorAutenticacionDonaTrack(ClienteAutenticacion autenticacion, RestClient.Builder builder,
            @Value("${app.donaciones.url}") String urlDonaciones) {
        this.autenticacion = autenticacion;
        this.donaciones = builder.clone().baseUrl(urlDonaciones).build();
    }

    @Override
    public Authentication authenticate(Authentication pedido) throws AuthenticationException {
        String email = pedido.getName();
        String contrasena = pedido.getCredentials() == null ? "" : pedido.getCredentials().toString();
        SesionAutenticacion sesion;
        try {
            sesion = autenticacion.login(email, contrasena);
        } catch (ErrorServicioException e) {
            if (e.esNoAutorizado() || e.getEstado() == 400) {
                log.warn("Login fallido: credenciales inválidas");
                throw new BadCredentialsException("Email o contraseña incorrectos.");
            }
            log.warn("Login fallido: autenticación respondió {}", e.getEstado());
            throw new AuthenticationServiceException(e.getMessage(), e);
        }
        if (sesion.rol() == null) {
            log.warn("Login fallido: el usuario {} no tiene un rol de DonaTrack", sesion.idUsuario());
            throw new BadCredentialsException("El usuario no tiene un rol de DonaTrack.");
        }
        Authentication autenticado = autenticacionDe(sesion);
        log.info("Login exitoso: usuario {} con rol {}", sesion.idUsuario(), sesion.rol());
        return autenticado;
    }

    /**
     * Usuario logueado a partir de la respuesta de autenticación (login, Google o renovación de tokens). Sin rol: entró
     * con Google por primera vez, queda con REGISTRO_PENDIENTE y todavía no tiene persona en donaciones.
     */
    public Authentication autenticacionDe(SesionAutenticacion sesion) {
        String rol = sesion.rol() == null ? UsuarioWeb.REGISTRO_PENDIENTE : sesion.rol();
        JsonNode persona = sesion.rol() == null ? null : personaDe(sesion);
        UsuarioWeb usuario = new UsuarioWeb(sesion.idUsuario(), sesion.email(), nombreDe(sesion), rol,
            uuid(persona, "idDonante"), uuid(persona, "idEntidad"), sesion.debeCambiarContrasena(),
            TokensSesion.de(sesion));
        return UsernamePasswordAuthenticationToken.authenticated(usuario, null,
            List.of(new SimpleGrantedAuthority("ROLE_" + rol)));
    }

    /** Nombre y apellido desde /me; si autenticación no responde, el login sigue y se muestra el email. */
    private String nombreDe(SesionAutenticacion sesion) {
        try {
            JsonNode yo = autenticacion.me(sesion.accessToken());
            String nombre = yo != null && yo.hasNonNull("nombre") ? yo.get("nombre").asText() : "";
            String apellido = yo != null && yo.hasNonNull("apellido") ? yo.get("apellido").asText() : "";
            return (nombre + " " + apellido).trim();
        } catch (ErrorServicioException e) {
            return null;
        }
    }

    /** Persona del usuario en donaciones; null para admins y choferes (no tienen persona). */
    private JsonNode personaDe(SesionAutenticacion sesion) {
        try {
            return donaciones.get().uri("/personas/yo")
                .headers(h -> h.setBearerAuth(sesion.accessToken()))
                .retrieve().body(JsonNode.class);
        } catch (HttpClientErrorException.NotFound e) {
            return null;
        } catch (RestClientException e) {
            throw new AuthenticationServiceException("No se pudo consultar el servicio de donaciones.", e);
        }
    }

    private static UUID uuid(JsonNode persona, String campo) {
        return persona == null || !persona.hasNonNull(campo) ? null : UUID.fromString(persona.get(campo).asText());
    }

    @Override
    public boolean supports(Class<?> tipo) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(tipo);
    }
}
