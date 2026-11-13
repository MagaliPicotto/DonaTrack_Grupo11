package com.donaciones.serviciodonacionesydonantes.plugins.autenticacion;

import java.util.List;
import java.util.Map;

import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.donaciones.serviciodonacionesydonantes.autorizacion.models.Rol;
import com.donaciones.serviciodonacionesydonantes.autorizacion.models.UsuarioLogueado;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AutorizacionResponse;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoAutenticadoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.ServicioExternoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SinPermisoException;
import com.donaciones.serviciodonacionesydonantes.plugins.InterceptorTokenInterno;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AltaUsuarioLote;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.ResultadoAltaLote;

/**
 * Cliente del servicio de autenticación (con el token interno): autoriza los pedidos que llegan a este servicio y
 * mantiene los usuarios al día cuando cambian las personas (baja, cambio de email, importación).
 */
@Component
public class ClienteAutenticacion {

    private final RestClient restClient;

    public ClienteAutenticacion(RestClient.Builder builder, AutenticacionProperties propiedades,
            InterceptorTokenInterno tokenInterno) {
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

    /** Deshabilita el usuario de una persona dada de baja. */
    public void deshabilitarUsuario(String idUsuario) {
        try {
            restClient.patch().uri("/usuarios/{id}/deshabilitar", idUsuario).retrieve().toBodilessEntity();
        } catch (HttpClientErrorException.NotFound e) {
            // El usuario ya no existe en Keycloak: no hay nada que deshabilitar.
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo deshabilitar el usuario en el servicio de autenticación", e);
        }
    }

    /** Cambia el email de ingreso del usuario. ConflictoException si ya lo usa otro usuario. */
    public void cambiarEmail(String idUsuario, String email) {
        try {
            restClient.patch()
                .uri("/usuarios/{id}/email", idUsuario)
                .contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("email", email))
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            if (e.getStatusCode() == HttpStatus.CONFLICT) {
                throw new ConflictoException("El email " + email + " ya lo usa otro usuario.");
            }
            throw new ServicioExternoException("El servicio de autenticación rechazó el cambio de email", e);
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo cambiar el email en el servicio de autenticación", e);
        }
    }

    /** Da usuario a un lote de personas (hasta 500). Idempotente por email del lado de autenticación. */
    public List<ResultadoAltaLote> darUsuarios(List<AltaUsuarioLote> personas) {
        try {
            List<ResultadoAltaLote> resultados = restClient.post()
                .uri("/usuarios/lote")
                .contentType(MediaType.APPLICATION_JSON)
                .body(personas)
                .retrieve()
                .body(new ParameterizedTypeReference<List<ResultadoAltaLote>>() { });
            return resultados == null ? List.of() : resultados;
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo dar usuarios en el servicio de autenticación", e);
        }
    }
}
