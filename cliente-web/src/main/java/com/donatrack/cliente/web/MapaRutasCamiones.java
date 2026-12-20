package com.donatrack.cliente.web;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.web.admin.AdminApiRest;
import com.donatrack.cliente.web.admin.AdminRutasController;
import com.fasterxml.jackson.databind.JsonNode;

/**
 * Mapa de seguimiento de la entidad y del donante: la ruta completa de hoy de cada camión que lleva sus donaciones,
 * con el mismo mapa que el admin (js/admin/rutas.js): depósito, paradas numeradas (llenas las recorridas) y el camión
 * en la última por la que pasó. Las paradas van con su dirección (los nombres de las otras entidades no se piden).
 * Una ruta que todavía no salió se muestra como recorrido planificado, sin el camión.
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

    /** Sin salir, el camión no está en ninguna parada del recorrido: no se dibuja. */
    private static void sinCamionSiNoSalio(Map<String, Object> ruta) {
        if ("Sin iniciar".equals(ruta.get("estado"))) {
            ruta.put("latitud", null);
            ruta.put("longitud", null);
            ruta.put("camionEnParada", false);
        }
    }

    /** Ruta de un camión en un día; fecha null es hoy. */
    public record RutaBuscada(String patente, LocalDate fecha) {
    }

    /** Rutas de hoy de esos camiones. */
    public static List<Map<String, Object>> de(ConexionBroker broker, Collection<String> patentes) {
        return deRutas(broker, patentes.stream().map(p -> new RutaBuscada(p, null)).toList());
    }

    /** Rutas de esos camiones en esos días: un pedido por día. */
    public static List<Map<String, Object>> deRutas(ConexionBroker broker, Collection<RutaBuscada> rutas) {
        LocalDate hoy = LocalDate.now();
        Map<LocalDate, Set<String>> porDia = new TreeMap<>();
        for (RutaBuscada r : rutas) {
            if (r.patente() != null) {
                porDia.computeIfAbsent(r.fecha() == null ? hoy : r.fecha(), f -> new LinkedHashSet<>()).add(r.patente());
            }
        }
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (Map.Entry<LocalDate, Set<String>> dia : porDia.entrySet()) {
            try {
                JsonNode lista = broker.sinAviso().getRequest("/rutas", Map.of("fecha", dia.getKey().toString()),
                        JsonNode.class);
                AdminApiRest.rutasDeLista(lista, dia.getKey(), Map.of()).stream()
                        .filter(r -> dia.getValue().contains(r.patente()))
                        .map(AdminRutasController::paraMapa)
                        .peek(MapaRutasCamiones::nombrarParadas)
                        .peek(MapaRutasCamiones::sinCamionSiNoSalio)
                        .forEach(resultado::add);
            } catch (ConexionException e) {
                // sin el mapa de ese día: la página muestra igual las entregas
            }
        }
        return resultado;
    }
}
