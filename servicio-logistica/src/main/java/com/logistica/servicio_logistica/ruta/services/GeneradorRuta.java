package com.logistica.servicio_logistica.ruta.services;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;
import java.util.stream.Collectors;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.services.GestorCamiones;
import com.logistica.servicio_logistica.conexiones.RutaOptimaClient;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.models.Ruta;

@Service
public class GeneradorRuta {
    private static final Logger log = LoggerFactory.getLogger(GeneradorRuta.class);
    private static final int MAX_ENTREGAS_POR_RUTA = 100;

    private final GestorEntregas gestorEntregas;
    private final GestorCamiones gestorCamiones;
    private final GestorRuta gestorRuta;
    private final RutaOptimaClient rutaOptimaClient;
    private final Direccion direccionOrigen = new Direccion("Mozart", 2030, "Cdad. Autónoma de Buenos Aires", 
                                                "Cdad. Autónoma de Buenos Aires", "Argentina", "", "");

    public GeneradorRuta(GestorEntregas gestorEntregas, GestorCamiones gestorCamiones,
                            GestorRuta gestorRuta, RutaOptimaClient rutaOptimaClient) {
        this.gestorEntregas = gestorEntregas;
        this.gestorCamiones = gestorCamiones;
        this.gestorRuta = gestorRuta;
        this.rutaOptimaClient = rutaOptimaClient;
    }

    public List<Ruta> generarRuta() {
        LocalDate hoy = LocalDate.now();
        // Un camión que ya tiene ruta hoy no recibe otra (p. ej. si se corre la generación a mano después del job).
        List<Camion> camiones = gestorCamiones.buscarCamionesDisponibles().stream()
            .filter(camion -> gestorRuta.obtenerRuta(camion.getPatente(), hoy) == null)
            .toList();
        List<Entrega> entregas = gestorEntregas.buscarEntregasPendientes();
        List<List<Entrega>> entregasPorCuadrante = dividirEntregasPorCuadrante(entregas);

        List<Ruta> rutasGeneradas = new ArrayList<>();
        int indexCamion = 0;

        for (List<Entrega> entregasCuadrante : entregasPorCuadrante) {
            if (indexCamion >= camiones.size()) { break; }
            if (entregasCuadrante.isEmpty()) { continue; }

            Queue<Entrega> entregasOrdenadas = new LinkedList<>(ordenarPorCercania(entregasCuadrante));
            indexCamion = asignarEntregasDeCuadrante(entregasOrdenadas, camiones, indexCamion, rutasGeneradas);
        }

        gestorRuta.agregarVariasRutas(rutasGeneradas);
        // Una línea por camión: son pocas por ejecución.
        for (Ruta ruta : rutasGeneradas) {
            log.info("Ruta generada. Camión {}, fecha {}, entregas: {}.",
                ruta.getPatenteCamion(), ruta.getFecha(), ruta.getIdsEntregas().size());
        }
        log.info("Generación de rutas: {} camiones disponibles, {} entregas pendientes, {} rutas generadas.",
            camiones.size(), entregas.size(), rutasGeneradas.size());
        return rutasGeneradas;
    }

    private int asignarEntregasDeCuadrante(Queue<Entrega> entregasCuadrante, List<Camion> camiones,
                                            int indexCamion, List<Ruta> rutasGeneradas) {
        while (!entregasCuadrante.isEmpty() && indexCamion < camiones.size()) {
            Camion camionActual = camiones.get(indexCamion);    
            List<Entrega> entregasCamion = new ArrayList<>();
            float pesoAcumulado = 0;
            float volumenAcumulado = 0;

            Iterator<Entrega> iterador = entregasCuadrante.iterator();
            while (iterador.hasNext()) {
                if (entregasCamion.size() >= MAX_ENTREGAS_POR_RUTA) {
                    break;
                }

                Entrega entrega = iterador.next();

                if (entregaEntraEnCamion(entrega, camionActual, pesoAcumulado, volumenAcumulado)) {
                    entregasCamion.add(entrega);
                    pesoAcumulado += entrega.calcularPeso();
                    volumenAcumulado += entrega.calcularVolumen();
                    iterador.remove();
                }
            }

            if (!entregasCamion.isEmpty()) {
                // Se guarda el cambio: si no, la entrega sigue sin enrutar en Mongo y nunca aparece en listas-para-entrega.
                entregasCamion.forEach(entrega -> {
                    entrega.setEnrutada(true);
                    gestorEntregas.guardarEntrega(entrega);
                });
                
                //convertimos la lista de entregas a una lista de ids de entregas
                List<String> idsEntregas = entregasCamion.stream()
                .map(entrega -> entrega.getId())
                .collect(Collectors.toList());
                
                //para poder generar la ruta
                rutasGeneradas.add(new Ruta(camionActual.getPatente(), LocalDate.now(), idsEntregas));
            }

            indexCamion++;
        }

        return indexCamion;
    }

    // Chequea que la entrega no haga superar al camion sus limites de peso, volumen y altura.
    private boolean entregaEntraEnCamion(Entrega entrega, Camion camion, float pesoAcumulado, float volumenAcumulado) {
        float pesoEntrega = entrega.calcularPeso();
        float volumenEntrega = entrega.calcularVolumen();
        float alturaEntrega = entrega.calcularAltura();

        return pesoAcumulado + pesoEntrega <= camion.getPeso()
            && volumenAcumulado + volumenEntrega <= camion.getVolumen()
            && alturaEntrega <= camion.getAltura();
    }

    private List<List<Entrega>> dividirEntregasPorCuadrante(List<Entrega> entregas) {
        List<List<Entrega>> entregasPorCuadrante = new ArrayList<>();
        for (int i = 0; i < 4; i++) {
            entregasPorCuadrante.add(new ArrayList<>());
        }

        for (Entrega entrega : entregas) {
            int cuadrante = entrega.getCuadrante();
            int index = cuadrante - 1;
            entregasPorCuadrante.get(index).add(entrega);
        }

        return entregasPorCuadrante;
    }

    /** Orden de respaldo: desde el depósito (Mozart 2030, CABA), siempre a la parada más cercana que quede. */
    static List<Direccion> porVecinoMasCercano(List<Direccion> direcciones) {
        List<Direccion> pendientes = new ArrayList<>(direcciones);
        List<Direccion> orden = new ArrayList<>();
        double lat = -34.6346;
        double lon = -58.4655;
        while (!pendientes.isEmpty()) {
            Direccion masCercana = pendientes.get(0);
            double mejor = Double.MAX_VALUE;
            for (Direccion d : pendientes) {
                if (d.getLatitud() == null || d.getLongitud() == null) {
                    continue;
                }
                double distancia = Math.pow(d.getLatitud() - lat, 2) + Math.pow(d.getLongitud() - lon, 2);
                if (distancia < mejor) {
                    mejor = distancia;
                    masCercana = d;
                }
            }
            pendientes.remove(masCercana);
            orden.add(masCercana);
            if (masCercana.getLatitud() != null && masCercana.getLongitud() != null) {
                lat = masCercana.getLatitud();
                lon = masCercana.getLongitud();
            }
        }
        return orden;
    }

    private List<Entrega> ordenarPorCercania(List<Entrega> entregas) {
        // Por identidad de la dirección y no por su texto: dos entregas pueden ir a la misma dirección (p. ej. una
        // que volvió a pendiente y una nueva para la misma entidad) y por texto una pisaba a la otra.
        java.util.Map<Direccion, Entrega> entregasMap = new java.util.IdentityHashMap<>();
        List<Direccion> direcciones = new ArrayList<>();
        List<Entrega> entregasOrdenadas = new ArrayList<>();

        // Mapeo la entrega con su dirección formateada para poder ordenar por cercanía
        // y guardo las direcciones en un array auxiliar
        for (Entrega entrega : entregas) {
            entregasMap.put(entrega.getDireccionEntrega(), entrega);
            direcciones.add(entrega.getDireccionEntrega());
        }

        try {
            direcciones = rutaOptimaClient.obtenerRutaOptima(direcciones, direccionOrigen);
        } catch (RuntimeException e) {
            log.warn("Optimizador de rutas no disponible ({}): se ordenan {} paradas por cercanía.",
                e.getClass().getSimpleName(), direcciones.size());
            direcciones = porVecinoMasCercano(direcciones);
        }

        for (Direccion direccion : direcciones) {
            Entrega entrega = entregasMap.get(direccion);
            entregasOrdenadas.add(entrega);
        }

        return entregasOrdenadas;
    }
}
