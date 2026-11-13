package com.donatrack.autenticacion.donaciones.client;

import java.util.Optional;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import com.donatrack.autenticacion.config.ServiciosProperties;
import com.donatrack.autenticacion.donaciones.dto.PersonaUsuario;
import com.donatrack.autenticacion.excepciones.ConflictoException;
import com.donatrack.autenticacion.excepciones.ServicioExternoException;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Cliente del servicio de donaciones, que es dueño de las personas (donantes y entidades). Se autentica con el token
 * interno. Los 409 de donaciones se traducen a ConflictoException y los demás 4xx a IllegalArgumentException (400),
 * para que quien registra vea el motivo.
 */
@Component
public class ClienteDonaciones {

    private final RestClient restClient;

    public ClienteDonaciones(RestClient.Builder builder, ServiciosProperties servicios) {
        this.restClient = builder.clone()
            .baseUrl(servicios.donacionesUrl())
            .defaultHeaders(headers -> headers.setBearerAuth(servicios.tokenInterno()))
            .build();
    }

    /** Crea el donante (cuerpo con el formato de POST /donantes) vinculado al usuario. Devuelve el id de la persona. */
    public UUID crearDonante(JsonNode datos, String idUsuario) {
        try {
            UUID id = restClient.post()
                .uri("/donantes?idUsuario={idUsuario}", idUsuario)
                .contentType(MediaType.APPLICATION_JSON)
                .body(datos)
                .retrieve()
                .body(UUID.class);
            if (id == null) {
                throw new ServicioExternoException("Donaciones no devolvió el id del donante creado", null);
            }
            return id;
        } catch (HttpClientErrorException e) {
            throw traducir(e, "el donante");
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo crear el donante en el servicio de donaciones", e);
        }
    }

    /** Crea la entidad (cuerpo con el formato de POST /entidades) vinculada al usuario. Devuelve el id de la entidad. */
    public UUID crearEntidad(JsonNode datos, String idUsuario) {
        try {
            JsonNode entidad = restClient.post()
                .uri("/entidades?idUsuario={idUsuario}", idUsuario)
                .contentType(MediaType.APPLICATION_JSON)
                .body(datos)
                .retrieve()
                .body(JsonNode.class);
            if (entidad == null || !entidad.hasNonNull("id")) {
                throw new ServicioExternoException("Donaciones no devolvió el id de la entidad creada", null);
            }
            return UUID.fromString(entidad.get("id").asText());
        } catch (HttpClientErrorException e) {
            throw traducir(e, "la entidad");
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo crear la entidad en el servicio de donaciones", e);
        }
    }

    /** Persona con ese email (contacto MAIL), o vacío si no hay ninguna. */
    public Optional<PersonaUsuario> buscarPorEmail(String email) {
        try {
            return Optional.ofNullable(restClient.get()
                .uri("/personas/por-email?email={email}", email)
                .retrieve()
                .body(PersonaUsuario.class));
        } catch (HttpClientErrorException.NotFound e) {
            return Optional.empty();
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo consultar la persona en el servicio de donaciones", e);
        }
    }

    /** Vincula una persona existente (sin usuario) al usuario. ConflictoException si ya tenía uno. */
    public void vincularUsuario(UUID idPersona, String idUsuario) {
        try {
            restClient.patch()
                .uri("/personas/{id}/usuario", idPersona)
                .contentType(MediaType.APPLICATION_JSON)
                .body(new VinculoUsuario(idUsuario))
                .retrieve()
                .toBodilessEntity();
        } catch (HttpClientErrorException e) {
            throw traducir(e, "el vínculo con el usuario");
        } catch (RestClientException e) {
            throw new ServicioExternoException("No se pudo vincular el usuario en el servicio de donaciones", e);
        }
    }

    private static RuntimeException traducir(HttpClientErrorException e, String que) {
        String detalle = detalle(e);
        if (e.getStatusCode() == HttpStatus.CONFLICT) {
            return new ConflictoException("Donaciones rechazó " + que + ": " + detalle);
        }
        if (e.getStatusCode().is4xxClientError() && e.getStatusCode() != HttpStatus.UNAUTHORIZED
                && e.getStatusCode() != HttpStatus.FORBIDDEN) {
            return new IllegalArgumentException("Donaciones rechazó " + que + ": " + detalle);
        }
        return new ServicioExternoException("Donaciones rechazó " + que + " (" + e.getStatusCode() + ")", e);
    }

    private static String detalle(HttpClientErrorException e) {
        try {
            JsonNode cuerpo = e.getResponseBodyAs(JsonNode.class);
            if (cuerpo != null && cuerpo.hasNonNull("detail")) {
                return cuerpo.get("detail").asText();
            }
        } catch (RuntimeException ignorada) {
            // El cuerpo no era JSON: se usa tal cual.
        }
        String texto = e.getResponseBodyAsString();
        return texto.isBlank() ? e.getStatusText() : texto;
    }

    private record VinculoUsuario(String idUsuario) {
    }
}
