package com.donaciones.serviciodonacionesydonantes.necesidad.jobs;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;

@Component
public class FinalizadorPeriodos {

    private final GestorNecesidades gestorNecesidades;

    public FinalizadorPeriodos(GestorNecesidades gestorNecesidades) {
        this.gestorNecesidades = gestorNecesidades;
    }

    /** Cierra los períodos vencidos y guarda el cambio. Las recurrentes desactivadas no se tocan. */
    @Scheduled(cron = "${app.necesidades.cron}", zone = "America/Argentina/Buenos_Aires")
    public void finalizarPeriodosCumplidos() {
        gestorNecesidades.finalizarPeriodosVencidos();
    }
}
