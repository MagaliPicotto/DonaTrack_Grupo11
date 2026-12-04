package com.donaciones.serviciodonacionesydonantes.asignacion.jobs;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AlgoritmoAsignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Prioridad;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

@Component
public class GeneradorAsignacionesPosibles {

    private static final Logger log = LoggerFactory.getLogger(GeneradorAsignacionesPosibles.class);

    private final GestorDonaciones gestorDonaciones;
    private final GestorAsignacion gestorAsignacion;
    private final GestorEntidadesBeneficiarias gestorEntidades;
    private final List<AlgoritmoAsignacion> algoritmos;

    public GeneradorAsignacionesPosibles(
            GestorDonaciones gestorDonaciones,
            GestorAsignacion gestorAsignacion,
            GestorEntidadesBeneficiarias gestorEntidades
    ) {
        this.gestorDonaciones = gestorDonaciones;
        this.gestorAsignacion = gestorAsignacion;
        this.gestorEntidades = gestorEntidades;
        this.algoritmos = List.of(new Prioridad(gestorAsignacion), new CompatibilidadSemantica());
    }

    // Cuando lo ejecuta el scheduler el resultado se ignora; el endpoint manual lo devuelve.
    @Scheduled(cron = "${app.asignaciones.cron}", zone = "America/Argentina/Buenos_Aires")
    public List<Resultado> generarAsignacionesPosibles() {
        long inicio = System.currentTimeMillis();
        log.info("Job GeneradorAsignacionesPosibles: inicio");
        List<Resultado> generadas = new ArrayList<>();
        int revisadas = 0;
        int opcionesGeneradas = 0;

        for (DonacionIndependiente donacion : gestorDonaciones.obtenerTodasLasDonacionesIndependientes()) {
            revisadas++;
            if (!(donacion.estadoActual() instanceof EnDeposito)) {
                continue;
            }
            if (gestorAsignacion.hayPosibles(donacion.getId())) {
                continue;
            }

            List<AsignacionPosible> opciones = obtenerEntidadesPosibles(donacion);
            opciones.forEach(gestorAsignacion::guardarPosible);
            generadas.add(new Resultado(donacion.getId(), opciones));
            opcionesGeneradas += opciones.size();
            log.debug("Asignaciones posibles para la donación {}: {} opciones", donacion.getId(), opciones.size());
        }

        log.info("Job GeneradorAsignacionesPosibles: fin en {} ms; {} donaciones revisadas, {} con opciones nuevas, "
                + "{} asignaciones posibles generadas (algoritmos: {})",
                System.currentTimeMillis() - inicio, revisadas, generadas.size(), opcionesGeneradas,
                algoritmos.stream().map(a -> a.getClass().getSimpleName()).toList());
        return generadas;
    }

    // Primero se ofrecen las necesidades pendientes; solo si no hay ninguna opción se suman las satisfechas.
    private List<AsignacionPosible> obtenerEntidadesPosibles(DonacionIndependiente donacion) {
        List<AsignacionPosible> opciones = filtrarRankings(rankings(donacion, false));
        if (opciones.isEmpty()) {
            opciones = filtrarRankings(rankings(donacion, true));
        }
        return opciones;
    }

    private List<List<AsignacionPosible>> rankings(DonacionIndependiente donacion, boolean incluirSatisfechas) {
        List<List<AsignacionPosible>> rankings = new ArrayList<>();
        for (AlgoritmoAsignacion algoritmo : this.algoritmos) {
            rankings.add(algoritmo.armarRanking(
                    donacion,
                    this.gestorEntidades.getEntidadesBeneficiarias(),
                    incluirSatisfechas));
        }
        return rankings;
    }

    private List<AsignacionPosible> filtrarRankings(List<List<AsignacionPosible>> rankings) {
        if (rankings.isEmpty()) {
            return new ArrayList<>();
        }

        List<AsignacionPosible> coincidencias = new ArrayList<>();
        for (AsignacionPosible opcion : rankings.get(0)) {
            boolean estaEnTodos = true;
            for (int i = 1; i < rankings.size(); i++) {
                if (!contieneNecesidad(rankings.get(i), opcion.getNecesidad())) {
                    estaEnTodos = false;
                    break;
                }
            }
            if (estaEnTodos) {
                coincidencias.add(opcion);
            }
        }

        if (coincidencias.isEmpty()) {
            return unionRankings(rankings);
        }
        return coincidencias;
    }

    // Las opciones se comparan por necesidad: una misma entidad puede tener varias.
    private boolean contieneNecesidad(List<AsignacionPosible> ranking, Necesidad necesidad) {
        return ranking.stream().anyMatch(o -> Objects.equals(o.getNecesidad().getId(), necesidad.getId()));
    }

    private List<AsignacionPosible> unionRankings(List<List<AsignacionPosible>> rankings) {
        List<AsignacionPosible> union = new ArrayList<>();
        for (List<AsignacionPosible> ranking : rankings) {
            for (AsignacionPosible opcion : ranking) {
                if (!contieneNecesidad(union, opcion.getNecesidad())) {
                    union.add(opcion);
                }
            }
        }
        return union;
    }

    /** Lo que se generó para una donación en esta corrida. Las filas ya están guardadas. */
    public record Resultado(UUID idDonacion, List<AsignacionPosible> opciones) {
    }
}
