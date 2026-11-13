package com.broker.broker.autorizacion.client;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.broker.broker.autorizacion.dto.AutorizacionResponse;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.autorizacion.models.UsuarioLogueado;
import com.broker.broker.config.AutenticacionProperties;
import com.broker.broker.config.InterceptorTokenInterno;
import com.broker.broker.excepciones.NoAutenticadoException;
import com.broker.broker.excepciones.ServicioExternoException;
import com.broker.broker.excepciones.SinPermisoException;

/** Cliente del servicio de autenticación (con el token interno): autoriza los pedidos que llegan al broker. */
@Component
public class ClienteAutenticacion {

    private final RestClient restClient;

    public ClienteAutenticacion(AutenticacionProperties propiedades, InterceptorTokenInterno tokenInterno) {
        this.restClient = RestClient.builder().baseUrl(propiedades.url()).requestInterceptor(tokenInterno).build();
    }

    /**
     * Le pregunta a autenticación si el dueño del token puede usar un endpoint que exige esos roles (vacío: solo
     * identificarlo). Devuelve quién es. NoAutenticadoException (401) si el token es inválido; SinPermisoException
     * (403) si no tiene el rol; ServicioExternoException (502) si autenticación no responde.
     */
    public UsuarioLogueado autorizar(String token, List<Rol> roles) {
        AutorizacionResponse respuesta;
        try {
            respuesta = restClient.post()
                .uri("/tokens/autorizacion")
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("token", token, "roles", roles.stream().map(Rol::name).toList()))
                .retrieve()
                .body(AutorizacionResponse.class);
        } catch (HttpClientErrorException.Unauthorized e) {
            throw new NoAutenticadoException("El token es inválido, venció o la sesión fue cerrada.");
        } catch (HttpClientErrorException.Forbidden e) {
            throw new SinPermisoException("No tenés permiso para realizar esta operación.");
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo autorizar el pedido en el servicio de autenticación", e);
        }
        if (respuesta == null) {
            throw new ServicioExternoException("El servicio de autenticación respondió vacío", null);
        }
        return new UsuarioLogueado(respuesta.idUsuario(), respuesta.email(), respuesta.rol());
    }
}
