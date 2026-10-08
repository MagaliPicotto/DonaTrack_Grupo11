package com.donaciones.serviciodonacionesydonantes.plugins;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;
import com.donaciones.serviciodonacionesydonantes.plugins.dto.CargarAsignacionDTO;

@Service
public class BrokerLogisticaClient {
    private final RestTemplate restTemplate;

    @Value("${app.broker.url}")
    private String url;

    public BrokerLogisticaClient() {
        this.restTemplate = new RestTemplate();
    }

    public void cargarAsignacion(int volumen, int altura, int peso, Direccion direccion) {
        String endpoint = url + "/donaciones";
        CargarAsignacionDTO body = new CargarAsignacionDTO(volumen, altura, peso, direccion);

        try {
            restTemplate.postForEntity(endpoint, body, Void.class);
        } catch (RestClientException e) {
            System.err.println("Error al enviar asignación al servicio de logística: " + e.getMessage());
            throw new RuntimeException("No se pudo enviar la asignación a logística", e);
        }
    }
}
