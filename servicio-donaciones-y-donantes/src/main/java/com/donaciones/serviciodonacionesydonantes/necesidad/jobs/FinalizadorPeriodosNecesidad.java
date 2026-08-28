package com.donaciones.serviciodonacionesydonantes.necesidad.jobs;

import java.time.LocalDate;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidadService;

@Component
public class FinalizadorPeriodosNecesidad {

    private final GestorNecesidadService gestorNecesidadService;

    public FinalizadorPeriodosNecesidad(GestorNecesidadService gestorNecesidadService) {
        this.gestorNecesidadService = gestorNecesidadService;
    }

    @Scheduled(cron = "${app.necesidades.cron}")
    public void finalizarPeriodosCumplidos() {
        for (NecesidadRecurrente recurrente : obtenerNecesidadesRecurrentes()) {
            if (LocalDate.now().isAfter(recurrente.getPeriodoActual().calcularFinPeriodo())) {
                recurrente.finalizarPeriodo();
            }
        }
    }

    private List<NecesidadRecurrente> obtenerNecesidadesRecurrentes() {
        return gestorNecesidadService.getNecesidades().stream()
            .filter(necesidad -> necesidad instanceof NecesidadRecurrente)
            .map(necesidad -> (NecesidadRecurrente) necesidad)
            .toList();
    }
}
