package com.donatrack.cliente.web;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.web.admin.AdminApiRest;
import com.donatrack.cliente.web.admin.AdminRutasController;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Mapa de seguimiento de la entidad y del donante: la ruta completa de hoy de cada camión que lleva sus donaciones,
 * con el mismo mapa que el admin (js/admin/rutas.js): depósito, paradas numeradas (llenas las recorridas) y el camión
 * en la última por la que pasó. Las paradas van con su dirección (los nombres de las otras entidades no se piden).
 */
public final class MapaRutasCamiones {

    private MapaRutasCamiones() {
    }

    /** Sin el nombre de la entidad, cada parada se presenta por su número (el popup muestra la dirección abajo). */
    @SuppressWarnings("unchecked")
    private static void nombrarParadas(Map<String, Object> ruta) {
        for (Map<String, Object> parada : (List<Map<String, Object>>) ruta.get("paradas")) {
            if ("—".equals(parada.get("entidad"))) {
                parada.put("entidad", "Parada " + parada.get("orden"));
            }
        }
    }

    public static List<Map<String, Object>> de(ConexionBroker broker, Collection<String> patentes) {
        List<String> buscadas = patentes.stream().filter(Objects::nonNull).distinct().toList();
        if (buscadas.isEmpty()) {
            return List.of();
        }
        LocalDate hoy = LocalDate.now();
        try {
            JsonNode lista = broker.sinAviso().getRequest("/rutas", Map.of("fecha", hoy.toString()), JsonNode.class);
            return AdminApiRest.rutasDeLista(lista, hoy, Map.of()).stream()
                    .filter(r -> buscadas.contains(r.patente()))
                    .map(AdminRutasController::paraMapa)
                    .peek(MapaRutasCamiones::nombrarParadas)
                    .toList();
        } catch (ConexionException e) {
            return List.of(); // sin mapa: la página muestra igual las entregas en camino
        }
    }
}
