package com.donatrack.cliente.web;

import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.stereotype.Component;

import com.donatrack.cliente.conexiones.ConexionDonaciones;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/** Provincias y ciudades del catálogo del servicio de donaciones (GET /ubicaciones, público), con caché corta. */
@Component
public class CatalogoUbicaciones {

    private static final Duration VIGENCIA = Duration.ofMinutes(10);
    private static final ObjectMapper JSON = new ObjectMapper();

    private final ConexionDonaciones donaciones;
    private Map<String, List<String>> cache = Map.of();
    private long cargadoEn;

    public CatalogoUbicaciones(ConexionDonaciones donaciones) {
        this.donaciones = donaciones;
    }

    public synchronized Map<String, List<String>> porProvincia() {
        if (cache.isEmpty() || System.currentTimeMillis() - cargadoEn > VIGENCIA.toMillis()) {
            try {
                JsonNode r = donaciones.sinAviso().getRequest("/ubicaciones", null, JsonNode.class);
                Map<String, List<String>> nuevo = new LinkedHashMap<>();
                if (r != null) {
                    r.fields().forEachRemaining(e -> {
                        List<String> ciudades = new ArrayList<>();
                        e.getValue().forEach(c -> ciudades.add(c.asText()));
                        nuevo.put(e.getKey(), ciudades);
                    });
                }
                cache = nuevo;
                cargadoEn = System.currentTimeMillis();
            } catch (ConexionException e) {
                // Sin catálogo los selects quedan vacíos; el servicio igual valida la dirección.
            }
        }
        return cache;
    }

    /** JSON seguro para incrustar en un script (sin cierres de etiqueta). */
    public String json() {
        try {
            return JSON.writeValueAsString(porProvincia()).replace("<", "\\u003c");
        } catch (Exception e) {
            return "{}";
        }
    }
}
