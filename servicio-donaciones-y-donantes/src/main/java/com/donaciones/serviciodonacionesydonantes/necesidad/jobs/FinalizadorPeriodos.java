package com.donaciones.serviciodonacionesydonantes.necesidad.jobs;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;

@Component
public class FinalizadorPeriodos {

    private final GestorNecesidades gestorNecesidades;

    public FinalizadorPeriodos(GestorNecesidades gestorNecesidades) {
        this.gestorNecesidades = gestorNecesidades;
    }

    /** Cierra los períodos vencidos. Las recurrentes desactivadas no se tocan (verificarFinPeriodo las ignora). */
    @Scheduled(cron = "${app.necesidades.cron}", zone = "America/Argentina/Buenos_Aires")
    public void finalizarPeriodosCumplidos() {
        obtenerNecesidadesRecurrentes().forEach(NecesidadRecurrente::verificarFinPeriodo);
    }

    private List<NecesidadRecurrente> obtenerNecesidadesRecurrentes() {
        return gestorNecesidades.getNecesidades().stream()
            .filter(necesidad -> necesidad instanceof NecesidadRecurrente)
            .map(necesidad -> (NecesidadRecurrente) necesidad)
            .toList();
    }
}
