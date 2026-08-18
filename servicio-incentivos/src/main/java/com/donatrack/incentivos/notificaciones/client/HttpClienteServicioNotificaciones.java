package com.donatrack.incentivos.notificaciones.client;

import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import com.donatrack.incentivos.config.ServicioNotificacionesProperties;
import com.donatrack.incentivos.donaciones.dominio.TipoContacto;
import com.donatrack.incentivos.notificaciones.client.dto.EnviarNotificacionRequest;

@Component
public class HttpClienteServicioNotificaciones implements ClienteServicioNotificaciones {

    private final RestClient restClient;

    public HttpClienteServicioNotificaciones(
        RestClient.Builder restClientBuilder,
        ServicioNotificacionesProperties properties
    ) {
        this.restClient = restClientBuilder.baseUrl(properties.getUrl()).build();
    }

    @Override
    public void enviarNotificacion(TipoContacto tipoContacto, String detalleContacto, String mensaje) {
        restClient.post()
            .uri("/api/notificaciones")
            .body(new EnviarNotificacionRequest(tipoContacto, detalleContacto, mensaje))
            .retrieve()
            .toBodilessEntity();
    }
}
