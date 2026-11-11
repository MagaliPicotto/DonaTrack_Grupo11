package com.donatrack.incentivos.donaciones.client;

import java.util.UUID;

import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.donatrack.incentivos.config.ServicioDonacionesProperties;
import com.donatrack.incentivos.donaciones.client.dto.PersonaActualResponse;

/**
 * Reenvía el token del usuario. No usa el token de este servicio: donaciones identificaría
 * al service account y no al donante que hizo el pedido.
 */
@Component
public class HttpConsultaPersonaActual implements ConsultaPersonaActual {

    private final RestClient restClient;

    public HttpConsultaPersonaActual(RestClient.Builder restClientBuilder, ServicioDonacionesProperties properties) {
        this.restClient = restClientBuilder.clone()
            .baseUrl(properties.getUrl())
            .build();
    }

    @Override
    public UUID idDonanteDelToken(String token) {
        PersonaActualResponse actual = restClient.get()
            .uri("/personas/actual")
            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
            .retrieve()
            .body(PersonaActualResponse.class);
        return actual == null ? null : actual.idDonante();
    }
}
