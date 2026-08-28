package com.logistica.servicio_logistica.conexiones;

import java.net.URI;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import com.fasterxml.jackson.databind.JsonNode;
import com.logistica.servicio_logistica.conexiones.dtos.RespuestaGeocode;

@Service
public class GeocodeClient {
    private static final String GEOCODE_URL = "https://geocode.googleapis.com/v4/geocode/address";
    private final RestTemplate restTemplate;
    private final String apiKey;

    public GeocodeClient(RestTemplate restTemplate, @Value("${google.maps.api.key}") String apiKey) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
    }

    public RespuestaGeocode obtenerCoordenadas(String direccion) {
        URI url = UriComponentsBuilder.fromUriString(GEOCODE_URL)
                .queryParam("address", direccion)
                .queryParam("key", apiKey)
                .build()
                .toUri();

        JsonNode respuesta = restTemplate.getForObject(url, JsonNode.class);

        JsonNode resultados = respuesta == null ? null : respuesta.path("results");
        if (resultados == null || !resultados.isArray() || resultados.isEmpty()) {
            throw new IllegalStateException("No se pudieron obtener las coordenadas para la direccion: " + direccion);
        }

        JsonNode resultado = resultados.get(0);
        JsonNode ubicacion = resultado.path("location");

        return new RespuestaGeocode(
                resultado.path("formattedAddress").asText(),
                ubicacion.path("latitude").asDouble(),
                ubicacion.path("longitude").asDouble()
        );
    }
}
