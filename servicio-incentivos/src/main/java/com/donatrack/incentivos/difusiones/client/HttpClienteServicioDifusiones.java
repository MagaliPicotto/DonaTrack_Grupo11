package com.donatrack.incentivos.difusiones.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.donatrack.incentivos.config.ServicioDifusionesProperties;
import com.donatrack.incentivos.difusiones.client.dto.EnviarHitoRequest;
import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;
import com.donatrack.incentivos.difusiones.dominio.PublicacionHito;

@Component
public class HttpClienteServicioDifusiones implements ClienteServicioDifusiones {

    private final RestClient restClient;
    private final ServicioDifusionesProperties properties;

    public HttpClienteServicioDifusiones(RestClient.Builder restClientBuilder, ServicioDifusionesProperties properties) {
        this.restClient = restClientBuilder.build();
        this.properties = properties;
    }

    @Override
    public void enviarN8NHito(PublicacionHito publicacion) {
        if (properties.getWebhookUrl() == null || properties.getWebhookUrl().isBlank()) {
            throw new IllegalStateException("No esta configurada la URL del webhook de difusiones.");
        }

        restClient.post()
            .uri(properties.getWebhookUrl())
            .body(new EnviarHitoRequest(
                publicacion.getNumero(),
                publicacion.getRedSocial().name(),
                publicacion.getTextoPromptImagen(),
                publicacion.getDescripcionPublicacion()
            ))
            .retrieve()
            .toBodilessEntity();

        publicacion.setEstado(EstadoPublicacionHito.ENVIADA_A_N8N);
        publicacion.setMensajeError(null);
    }
}

