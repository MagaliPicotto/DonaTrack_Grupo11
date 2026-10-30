package com.donaciones.serviciodonacionesydonantes.plugins;

import java.util.UUID;
import java.util.List;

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

    public void cargarAsignacion(UUID id, float volumen, float altura, float peso, Direccion direccion) {
        String endpoint = url + "/donaciones";
        CargarAsignacionDTO body = new CargarAsignacionDTO(id, volumen, altura, peso, direccion);

        try {
            restTemplate.postForEntity(endpoint, body, Void.class);
        } catch (RestClientException e) {
            System.err.println("Error al enviar asignación al servicio de logística: " + e.getMessage());
            throw new RuntimeException("No se pudo enviar la asignación a logística", e);
        }
    }

    public List<UUID> buscarDonacionesListasParaEntrega() {
        String endpoint = url + "/donaciones/listas-para-entrega";

        try {
            UUID[] ids = restTemplate.getForObject(endpoint, UUID[].class);
            return ids == null ? List.of() : List.of(ids);
        } catch (RestClientException e) {
            System.err.println("Error al consultar donaciones listas para entrega: " + e.getMessage());
            throw new RuntimeException("No se pudo consultar las donaciones listas para entrega", e);
        }
    }
}
