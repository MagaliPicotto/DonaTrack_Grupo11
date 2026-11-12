package com.broker.broker.seguridad;

import java.util.Map;

import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

/** Valida los tokens de usuario contra el servicio de autenticación (POST /tokens/validacion, con el token interno). */
@Component
public class ClienteAutenticacion implements ValidadorTokensUsuario {

    private final RestClient restClient;

    public ClienteAutenticacion(SeguridadProperties propiedades, InterceptorTokenInterno tokenInterno) {
        this.restClient = RestClient.builder().baseUrl(propiedades.url()).requestInterceptor(tokenInterno).build();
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
}
