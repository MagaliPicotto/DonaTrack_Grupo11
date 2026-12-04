package com.logistica.servicio_logistica.donacionAsignada.jobs;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;
import com.logistica.servicio_logistica.entrega.models.Entrega;

@Component
public class inicializadorCargaDonaciones {
    private static final Logger log = LoggerFactory.getLogger(inicializadorCargaDonaciones.class);
    private final GestorDonaciones gestorDonaciones;

    public inicializadorCargaDonaciones(GestorDonaciones gestorDonaciones) {
        this.gestorDonaciones = gestorDonaciones;
    }

    // Cuando lo ejecuta el scheduler el resultado se ignora; el endpoint manual lo devuelve.
    @Scheduled(cron = "0 45 0 * * *", zone = "America/Argentina/Buenos_Aires")
    public List<Entrega> ejecutarCargaDonaciones() {
        log.info("Job de carga de donaciones: inicio.");
        long inicio = System.currentTimeMillis();
        try {
            List<Entrega> entregas = this.gestorDonaciones.cargarDonacionesParaEntregar();
            log.info("Job de carga de donaciones: fin. Entregas generadas: {}. Duración: {} ms.",
                entregas == null ? 0 : entregas.size(), System.currentTimeMillis() - inicio);
            return entregas;
        } catch (RuntimeException e) {
            log.error("Job de carga de donaciones: falló después de {} ms.", System.currentTimeMillis() - inicio, e);
            throw e;
        }
    }
}
