package com.donatrack.incentivos.autenticacion.client;

import java.util.List;
import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.donatrack.incentivos.autenticacion.client.dto.AutorizacionResponse;
import com.donatrack.incentivos.autorizacion.dominio.Rol;
import com.donatrack.incentivos.autorizacion.dominio.UsuarioLogueado;
import com.donatrack.incentivos.config.AutenticacionProperties;
import com.donatrack.incentivos.config.InterceptorTokenInterno;
import com.donatrack.incentivos.excepciones.NoAutenticadoException;
import com.donatrack.incentivos.excepciones.ServicioExternoException;
import com.donatrack.incentivos.excepciones.SinPermisoException;

/** Cliente del servicio de autenticación (con el token interno): autoriza los pedidos que llegan a este servicio. */
@Component
public class ClienteAutenticacion {

    private final RestClient restClient;

    public ClienteAutenticacion(RestClient.Builder builder, AutenticacionProperties propiedades,
            InterceptorTokenInterno tokenInterno) {
        // clone(): el builder es compartido (HttpClientConfig) y no tiene que quedar con el token interno.
        this.restClient = builder.clone()
            .baseUrl(propiedades.url())
            .requestInterceptor(tokenInterno)
            .build();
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
