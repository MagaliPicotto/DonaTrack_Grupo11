package com.broker.broker.donacion.client;

import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import com.broker.broker.donacion.dto.DonacionAsignada;

@Service
public class ClienteLogisticaPropia implements ClienteLogistica {
    private final RestTemplate restTemplate;
    private final String url;

    public ClienteLogisticaPropia(
            RestTemplate restTemplate,
            @Value("${app.logistica.url}") String url) {
        this.restTemplate = restTemplate;
        this.url = url;
    }

    @Override
    public boolean estaDisponible() {
        try {
            Boolean disponible = restTemplate.getForObject(url + "/disponible", Boolean.class);
            return Boolean.TRUE.equals(disponible);
        } catch (RestClientException e) {
            return false;
        }
    }

    @Override
    public ResponseEntity<String> enviar(DonacionAsignada donacion) {
        try {
            ResponseEntity<String> respuesta = restTemplate.postForEntity(url + "/donaciones", donacion, String.class);
            return ResponseEntity.status(respuesta.getStatusCode()).body(respuesta.getBody());
        } catch (HttpStatusCodeException e) {
            return ResponseEntity.status(e.getStatusCode()).body(e.getResponseBodyAsString());
        }
    }

    public List<Integer> buscarDonacionesListasParaEntrega() {
        Integer[] ids = restTemplate.getForObject(url + "/donaciones/listas-para-entrega", Integer[].class);
        return ids == null ? List.of() : List.of(ids);
    }
}
