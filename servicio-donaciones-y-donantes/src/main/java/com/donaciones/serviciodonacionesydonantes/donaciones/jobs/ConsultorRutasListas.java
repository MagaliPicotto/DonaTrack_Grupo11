package com.donaciones.serviciodonacionesydonantes.donaciones.jobs;

import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Asignado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.plugins.broker.BrokerLogisticaClient;

@Component
public class ConsultorRutasListas {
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
        // Un id que donaciones no conoce se saltea: no debe impedir marcar al resto.
        List<DonacionIndependiente> donaciones = brokerLogisticaClient.buscarDonacionesListasParaEntrega().stream()
            .map(gestorDonaciones::buscarDonacionIndependienteSiExiste)
            .flatMap(Optional::stream)
            .toList();

        return planificarRutas(donaciones);
    }

    private List<UUID> planificarRutas(List<DonacionIndependiente> donaciones) {
        List<UUID> planificadas = new ArrayList<>();

        for (DonacionIndependiente donacion : donaciones) {
            if (donacion.estadoActual() instanceof Asignado asignado) {
                asignado.planificarRuta(donacion);
                gestorDonaciones.guardar(donacion);
                planificadas.add(donacion.getId());
            }
        }

        return planificadas;
    }
}
