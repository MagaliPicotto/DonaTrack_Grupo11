package com.donaciones.serviciodonacionesydonantes.asignacion.jobs;

import java.util.ArrayList;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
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

    // Cuando lo ejecuta el scheduler el resultado se ignora; el endpoint manual lo devuelve.
    @Scheduled(cron = "${app.asignaciones.cron}")
    public List<AsignacionesPosibles> generarAsignacionesPosibles() {
        List<AsignacionesPosibles> generadas = new ArrayList<>();

        for (DonacionIndependiente donacionIndependiente : gestorDonaciones.obtenerTodasLasDonacionesIndependientes()) {
            if (!(donacionIndependiente.estadoActual() instanceof EnDeposito)) {
                continue;
            }

            if (gestorAsignacion.obtenerAsignacionesPosiblesDonacion(donacionIndependiente.getId()) != null) {
                continue;
            }

            generadas.add(gestorAsignacion.generarAsignacionesPosibles(donacionIndependiente));
        }

        return generadas;
    }
}
