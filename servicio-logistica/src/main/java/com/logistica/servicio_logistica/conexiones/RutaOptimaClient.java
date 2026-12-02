package com.logistica.servicio_logistica.conexiones;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import com.fasterxml.jackson.databind.JsonNode;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;

@Service
public class RutaOptimaClient {
    private static final Logger log = LoggerFactory.getLogger(RutaOptimaClient.class);
    private static final String COMPUTE_ROUTES_URL = "https://routes.googleapis.com/directions/v2:computeRoutes";
    // El proveedor (Google Routes API) procesa como maximo 100 direcciones por ejecucion.
    private static final int TAMANIO_LOTE = 100;
    private final RestTemplate restTemplate;
    private final String apiKey;

    public RutaOptimaClient(RestTemplate restTemplate, @Value("${google.maps.api.key}") String apiKey) {
        this.restTemplate = restTemplate;
        this.apiKey = apiKey;
    }

    public List<Direccion> obtenerRutaOptima(List<Direccion> direcciones, Direccion origen) {
        if (direcciones == null || direcciones.size() < 3) {
            return direcciones;
        }

        if (direcciones.size() <= TAMANIO_LOTE) {
            return optimizarLote(direcciones, origen);
        }

        List<Direccion> resultado = new ArrayList<>();
        for (int i = 0; i < direcciones.size(); i += TAMANIO_LOTE) {
            int fin = Math.min(i + TAMANIO_LOTE, direcciones.size());
            resultado.addAll(optimizarLote(direcciones.subList(i, fin), origen));
        }

        return resultado;
    }

    private List<Direccion> optimizarLote(List<Direccion> direcciones, Direccion origen) {
        if (direcciones.size() < 3) {
            return direcciones;
        }

        Direccion destino = origen;
        List<Direccion> intermedias = direcciones;

        if (intermedias.size() == 1) {
            // Con un unico intermedio no hay nada que optimizar; ademas, para este caso
            // la API de Google devuelve -1 como indice (en vez de 0), que romperia el mapeo de abajo.
            return direcciones;
        }

        Map<String, Object> cuerpo = new LinkedHashMap<>();
        cuerpo.put("origin", Map.of("address", origen.formatearDireccion()));
        cuerpo.put("destination", Map.of("address", destino.formatearDireccion()));
        cuerpo.put("intermediates", intermedias.stream()
                .map(direccion -> Map.of("address", direccion.formatearDireccion()))
                .toList());
        cuerpo.put("travelMode", "DRIVE");
        cuerpo.put("optimizeWaypointOrder", true);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("X-Goog-Api-Key", apiKey);
        headers.set("X-Goog-FieldMask", "routes.optimizedIntermediateWaypointIndex");

        long inicio = System.currentTimeMillis();
        JsonNode respuesta;
        try {
            respuesta = restTemplate.postForObject(
                    COMPUTE_ROUTES_URL,
                    new HttpEntity<>(cuerpo, headers),
                    JsonNode.class
            );
        } catch (RuntimeException e) {
            // Sin el mensaje: el cuerpo de error del proveedor podría repetir direcciones.
            String estado = e instanceof org.springframework.web.client.RestClientResponseException r
                    ? String.valueOf(r.getStatusCode().value()) : e.getClass().getSimpleName();
            log.error("Falló la llamada al optimizador de rutas externo ({} paradas, {} ms). Estado: {}.",
                    intermedias.size(), System.currentTimeMillis() - inicio, estado);
            throw e;
        }

        JsonNode rutas = respuesta == null ? null : respuesta.path("routes");
        if (rutas == null || !rutas.isArray() || rutas.isEmpty()) {
            log.warn("El optimizador de rutas externo no devolvió rutas ({} paradas).", intermedias.size());
            throw new IllegalStateException("No se pudo calcular la ruta optima.");
        }

        JsonNode ordenOptimizado = rutas.get(0).path("optimizedIntermediateWaypointIndex");

        List<Direccion> resultado = new ArrayList<>();
        if (ordenOptimizado.isArray() && !ordenOptimizado.isEmpty()) {
            for (JsonNode indice : ordenOptimizado) {
                resultado.add(intermedias.get(indice.asInt()));
            }
        } else {
            resultado.addAll(intermedias);
        }
        log.info("Optimizador de rutas externo: {} paradas ordenadas en {} ms.", resultado.size(), System.currentTimeMillis() - inicio);
        return resultado;
    }
}