package com.broker.broker.autorizacion.client;

import java.util.Optional;
import java.util.UUID;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.broker.broker.autorizacion.dto.ParticipantesDonacion;
import com.broker.broker.autorizacion.dto.PersonaDeUsuario;
import com.broker.broker.config.InterceptorTokenInterno;
import com.broker.broker.excepciones.ServicioExternoException;

/**
 * Consultas a donaciones (con el token interno) para los chequeos de propiedad: quién es un usuario y de quién es una
 * donación (donante y entidad asignada). Sin caché.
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
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo consultar la persona del usuario en donaciones", e);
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
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo consultar la donación en donaciones", e);
        }
    }
}
