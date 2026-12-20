package com.donatrack.cliente.web;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import com.donatrack.cliente.conexiones.ConexionBroker;
import com.donatrack.cliente.conexiones.errores.ConexionException;
import com.donatrack.cliente.web.admin.AdminApiRest;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;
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

    /**
     * Ruta de un camión en un día (fecha null es hoy). codigo: la donación que lleva («D-» y los 8 primeros del id),
     * para quedarse con su ruta si el camión tiene más de una ese día; null, todas las del camión.
     */
    public record RutaBuscada(String patente, LocalDate fecha, String codigo) {

        public RutaBuscada(String patente, LocalDate fecha) {
            this(patente, fecha, null);
        }
    }

    /** Rutas de hoy de esos camiones. */
    public static List<Map<String, Object>> de(ConexionBroker broker, Collection<String> patentes) {
        return deRutas(broker, patentes.stream().map(p -> new RutaBuscada(p, null)).toList());
    }

    private static final DateTimeFormatter DIA = DateTimeFormatter.ofPattern("dd/MM");

    /**
     * Rutas de esos camiones en esos días (un pedido por día), cada una una sola vez. Las de otro día que hoy van con la
     * fecha en la patente («AB123CD · ruta del 05/12»): así se distinguen de la de hoy del mismo camión en el mapa.
     */
    public static List<Map<String, Object>> deRutas(ConexionBroker broker, Collection<RutaBuscada> rutas) {
        LocalDate hoy = LocalDate.now();
        Map<LocalDate, List<RutaBuscada>> porDia = new TreeMap<>();
        for (RutaBuscada r : rutas) {
            if (r.patente() != null) {
                porDia.computeIfAbsent(r.fecha() == null ? hoy : r.fecha(), f -> new ArrayList<>()).add(r);
            }
        }
        List<Map<String, Object>> resultado = new ArrayList<>();
        for (Map.Entry<LocalDate, List<RutaBuscada>> dia : porDia.entrySet()) {
            try {
                JsonNode lista = broker.sinAviso().getRequest("/rutas", Map.of("fecha", dia.getKey().toString()),
                        JsonNode.class);
                for (RutaDetalle ruta : elegidas(AdminApiRest.rutasDeLista(lista, dia.getKey(), Map.of()), dia.getValue())) {
                    Map<String, Object> datos = AdminRutasController.paraMapa(ruta);
                    nombrarParadas(datos);
                    sinCamionSiNoSalio(datos);
                    if (!dia.getKey().equals(hoy)) {
                        datos.put("patente", ruta.patente() + " · ruta del " + dia.getKey().format(DIA));
                    }
                    resultado.add(datos);
                }
            } catch (ConexionException e) {
                // sin el mapa de ese día: la página muestra igual las entregas
            }
        }
        return resultado;
    }

    /**
     * De las rutas de un día, la de cada donación buscada (la que tiene una parada con ella); si no se la encuentra o
     * no se busca una donación, todas las del camión. Cada ruta una sola vez.
     */
    private static List<RutaDetalle> elegidas(List<RutaDetalle> delDia, List<RutaBuscada> buscadas) {
        Map<RutaDetalle, Boolean> elegidas = new LinkedHashMap<>();
        for (RutaBuscada b : buscadas) {
            List<RutaDetalle> delCamion = delDia.stream().filter(r -> b.patente().equals(r.patente())).toList();
            List<RutaDetalle> conLaDonacion = b.codigo() == null ? List.of()
                    : delCamion.stream().filter(r -> lleva(r, b.codigo())).toList();
            (conLaDonacion.isEmpty() ? delCamion : conLaDonacion).forEach(r -> elegidas.put(r, true));
        }
        return new ArrayList<>(elegidas.keySet());
    }

    private static boolean lleva(RutaDetalle ruta, String codigo) {
        String prefijo = codigo.startsWith("D-") ? codigo.substring(2).toLowerCase() : codigo.toLowerCase();
        return ruta.paradas().stream().anyMatch(p -> p.idsDonaciones() != null
                && p.idsDonaciones().stream().anyMatch(id -> id != null && id.toLowerCase().startsWith(prefijo)));
    }
}
