package com.donaciones.serviciodonacionesydonantes.necesidad.jobs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.necesidad.services.GestorNecesidades;

@Component
public class FinalizadorPeriodos {

    private static final Logger log = LoggerFactory.getLogger(FinalizadorPeriodos.class);

    private final GestorNecesidades gestorNecesidades;

    public FinalizadorPeriodos(GestorNecesidades gestorNecesidades) {
        this.gestorNecesidades = gestorNecesidades;
    }

    /** Cierra los períodos vencidos y guarda el cambio. Las recurrentes desactivadas no se tocan. */
    @Scheduled(cron = "${app.necesidades.cron}", zone = "America/Argentina/Buenos_Aires")
    public void finalizarPeriodosCumplidos() {
        long inicio = System.currentTimeMillis();
        log.info("Job FinalizadorPeriodos: inicio");
        gestorNecesidades.finalizarPeriodosVencidos();
        log.info("Job FinalizadorPeriodos: fin en {} ms", System.currentTimeMillis() - inicio);
    }
}
