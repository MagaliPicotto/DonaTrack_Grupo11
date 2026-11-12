package com.broker.broker.seguridad;

import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Consultas a donaciones para los chequeos de propiedad: quién es un usuario (dueño del vínculo usuario ↔ persona)
 * y de quién es una donación (donante y entidad asignada). Sin caché.
 */
@Component
public class ClienteDonaciones {

    private final RestClient restClient;

    public ClienteDonaciones(@Value("${app.donaciones.url}") String urlDonaciones, InterceptorTokenInterno tokenInterno) {
        this.restClient = RestClient.builder().baseUrl(urlDonaciones).requestInterceptor(tokenInterno).build();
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

    /** Donante y entidad asignada de una donación independiente, o vacío si no existe. */
    public Optional<ParticipantesDonacion> participantes(UUID idDonacion) {
        try {
            return Optional.ofNullable(restClient.get()
                .uri("/donaciones-independientes/{id}", idDonacion)
                .retrieve()
                .body(ParticipantesDonacion.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        }
    }

    /** Lo que interesa de la respuesta de donaciones GET /donaciones-independientes/{id}. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record ParticipantesDonacion(UUID idDonacion, UUID idDonante, UUID idEntidad) {
    }
}
