package com.donatrack.incentivos.seguridad;

import java.util.Optional;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

/**
 * Le pregunta a donaciones (dueño del vínculo usuario ↔ persona) quién es un usuario. Sin caché: se consulta en cada
 * chequeo de propiedad.
 */
@Component
public class ResolvedorPersonas {

    private final RestClient restClient;

    public ResolvedorPersonas(RestClient.Builder builder, @Value("${servicios.donaciones.url}") String urlDonaciones,
            InterceptorTokenInterno tokenInterno) {
        this.restClient = builder.clone().baseUrl(urlDonaciones).requestInterceptor(tokenInterno).build();
    }

    /** Persona del usuario, o vacío si no tiene (admins, choferes). */
    public Optional<PersonaDeUsuario> personaDe(String idUsuario) {
        try {
            return Optional.ofNullable(restClient.get()
                .uri("/personas/por-usuario/{idUsuario}", idUsuario)
                .retrieve()
                .body(PersonaDeUsuario.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }
}
