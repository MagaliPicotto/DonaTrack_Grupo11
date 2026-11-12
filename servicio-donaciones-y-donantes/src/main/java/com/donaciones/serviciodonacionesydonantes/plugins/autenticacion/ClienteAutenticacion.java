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

import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.ServicioExternoException;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.AltaUsuarioLote;
import com.donaciones.serviciodonacionesydonantes.plugins.autenticacion.dto.ResultadoAltaLote;
import com.donaciones.serviciodonacionesydonantes.seguridad.ResultadoValidacion;
import com.donaciones.serviciodonacionesydonantes.seguridad.ValidadorTokensUsuario;

/**
 * Cliente del servicio de autenticación (con el token interno): valida los tokens de usuario que llegan a este
 * servicio y mantiene los usuarios al día cuando cambian las personas (baja, cambio de email, importación).
 */
@Component
public class ClienteAutenticacion implements ValidadorTokensUsuario {

    private final RestClient restClient;

    public ClienteAutenticacion(RestClient.Builder builder, AutenticacionProperties propiedades) {
        this.restClient = builder.clone()
            .baseUrl(propiedades.url())
            .defaultHeaders(headers -> headers.setBearerAuth(propiedades.tokenInterno()))
            .build();
    }

    @Override
    public ResultadoValidacion validar(String token) {
        ResultadoValidacion resultado = restClient.post()
            .uri("/tokens/validacion")
            .contentType(MediaType.APPLICATION_JSON)
            .body(Map.of("token", token))
            .retrieve()
            .body(ResultadoValidacion.class);
        return resultado == null ? ResultadoValidacion.inactivo() : resultado;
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
