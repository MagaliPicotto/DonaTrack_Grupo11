package com.donaciones.serviciodonacionesydonantes.donaciones.jobs;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Asignado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.plugins.BrokerLogisticaClient;

@Component
public class ConsultorRutasListas {
    private final GestorDonaciones gestorDonaciones;
    private final BrokerLogisticaClient brokerLogisticaClient;

    public ConsultorRutasListas(GestorDonaciones gestorDonaciones, BrokerLogisticaClient brokerLogisticaClient) {
        this.gestorDonaciones = gestorDonaciones;
        this.brokerLogisticaClient = brokerLogisticaClient;
    }

    @Scheduled(cron = "${app.rutas-listas.cron}", zone = "America/Argentina/Buenos_Aires")
    public void consultarRutasListas() {
        List<DonacionIndependiente> donaciones = brokerLogisticaClient.buscarDonacionesListasParaEntrega().stream()
            .map(gestorDonaciones::buscarDonacionIndependiente)
            .toList();

        planificarRutas(donaciones);
    }

    private void planificarRutas(List<DonacionIndependiente> donaciones) {
        for (DonacionIndependiente donacion : donaciones) {
            if (donacion.estadoActual() instanceof Asignado asignado) {
                asignado.planificarRuta(donacion);
            }
        }
    }
}
