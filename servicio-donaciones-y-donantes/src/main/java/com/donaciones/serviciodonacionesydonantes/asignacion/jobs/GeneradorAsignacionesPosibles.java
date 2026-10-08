package com.donaciones.serviciodonacionesydonantes.asignacion.jobs;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;

@Component
public class GeneradorAsignacionesPosibles {
    private final GestorDonaciones gestorDonaciones;
    private final GestorAsignacion gestorAsignacion;

    public GeneradorAsignacionesPosibles(GestorDonaciones gestorDonaciones, GestorAsignacion gestorAsignacion) {
        this.gestorDonaciones = gestorDonaciones;
        this.gestorAsignacion = gestorAsignacion;
    }

    @Scheduled(cron = "${app.asignaciones.cron}")
    public void generarAsignacionesPosibles() {
        for (DonacionIndependiente donacionIndependiente : gestorDonaciones.obtenerTodasLasDonacionesIndependientes()) {
            if (!(donacionIndependiente.estadoActual() instanceof EnDeposito)) {
                continue;
            }

            if (gestorAsignacion.obtenerAsignacionesPosiblesDonacion(donacionIndependiente.getId()) != null) {
                continue;
            }

            gestorAsignacion.generarAsignacionesPosibles(donacionIndependiente);
        }
    }
}
