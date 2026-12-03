package com.donaciones.serviciodonacionesydonantes.donaciones.jobs;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Asignado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.plugins.broker.BrokerLogisticaClient;

@Component
public class ConsultorRutasListas {
    private static final Logger log = LoggerFactory.getLogger(ConsultorRutasListas.class);

    private final GestorDonaciones gestorDonaciones;
    private final BrokerLogisticaClient brokerLogisticaClient;

    public ConsultorRutasListas(GestorDonaciones gestorDonaciones, BrokerLogisticaClient brokerLogisticaClient) {
        this.gestorDonaciones = gestorDonaciones;
        this.brokerLogisticaClient = brokerLogisticaClient;
    }

    // Devuelve los ids de las donaciones que pasaron a ListoParaEntregar.
    // Cuando lo ejecuta el scheduler el resultado se ignora; el endpoint manual lo devuelve.
    @Scheduled(cron = "${app.rutas-listas.cron}", zone = "America/Argentina/Buenos_Aires")
    public List<UUID> consultarRutasListas() {
        long inicio = System.currentTimeMillis();
        log.info("Job ConsultorRutasListas: inicio");
        // Un id que donaciones no conoce se saltea: no debe impedir marcar al resto.
        List<UUID> ids = brokerLogisticaClient.buscarDonacionesListasParaEntrega();
        List<DonacionIndependiente> donaciones = ids.stream()
            .map(gestorDonaciones::buscarDonacionIndependienteSiExiste)
            .flatMap(Optional::stream)
            .toList();
        if (donaciones.size() < ids.size()) {
            log.warn("Job ConsultorRutasListas: {} ids informados por logística no existen en donaciones",
                ids.size() - donaciones.size());
        }

        List<UUID> planificadas = planificarRutas(donaciones);
        log.info("Job ConsultorRutasListas: fin en {} ms; {} donaciones informadas por logística, {} pasaron a LISTO_PARA_ENTREGAR",
            System.currentTimeMillis() - inicio, ids.size(), planificadas.size());
        return planificadas;
    }

    private List<UUID> planificarRutas(List<DonacionIndependiente> donaciones) {
        List<UUID> planificadas = new ArrayList<>();

        for (DonacionIndependiente donacion : donaciones) {
            if (donacion.estadoActual() instanceof Asignado asignado) {
                asignado.planificarRuta(donacion);
                gestorDonaciones.guardar(donacion);
                planificadas.add(donacion.getId());
                log.debug("Cambio de estado de donación {}: ASIGNADO -> LISTO_PARA_ENTREGAR", donacion.getId());
            }
        }

        return planificadas;
    }
}
