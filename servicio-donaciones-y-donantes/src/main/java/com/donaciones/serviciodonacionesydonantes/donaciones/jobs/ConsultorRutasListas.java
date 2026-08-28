package com.donaciones.serviciodonacionesydonantes.donaciones.jobs;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Asignado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.plugins.LogisticaClient;

@Component
public class ConsultorRutasListas {
    private final GestorDonaciones gestorDonaciones;
    private final LogisticaClient clienteLogistica;

    public ConsultorRutasListas(GestorDonaciones gestorDonaciones, LogisticaClient clienteLogistica) {
        this.gestorDonaciones = gestorDonaciones;
        this.clienteLogistica = clienteLogistica;
    }

    @Scheduled(cron = "${app.rutas-listas.cron}")
    public void consultarRutasListas() {
        List<DonacionIndependiente> donaciones = clienteLogistica.buscarDonacionesListasParaEntrega().stream()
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
