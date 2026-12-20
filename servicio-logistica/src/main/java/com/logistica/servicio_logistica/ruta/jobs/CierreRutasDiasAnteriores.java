package com.logistica.servicio_logistica.ruta.jobs;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;

/**
 * Todas las noches (00:30, antes de la carga de entregas y de la generación de rutas) cierra las rutas de días
 * anteriores que quedaron abiertas con entregas en camino, para que se pueda informar que no se recibieron.
 */
@Component
public class CierreRutasDiasAnteriores {
    private static final Logger log = LoggerFactory.getLogger(CierreRutasDiasAnteriores.class);
    private static final ZoneId ZONA = ZoneId.of("America/Argentina/Buenos_Aires");
    private final GestorRuta gestorRuta;

    public CierreRutasDiasAnteriores(GestorRuta gestorRuta) {
        this.gestorRuta = gestorRuta;
    }

    // Cuando lo ejecuta el scheduler el resultado se ignora; el endpoint manual lo devuelve.
    @Scheduled(cron = "0 30 0 * * *", zone = "America/Argentina/Buenos_Aires")
    public List<Ruta> ejecutar() {
        log.info("Job de cierre de rutas de días anteriores: inicio.");
        try {
            List<Ruta> cerradas = gestorRuta.cerrarRutasDeDiasAnteriores(LocalDate.now(ZONA));
            log.info("Job de cierre de rutas de días anteriores: fin. Rutas cerradas: {}.", cerradas.size());
            return cerradas;
        } catch (RuntimeException e) {
            log.error("Job de cierre de rutas de días anteriores: falló.", e);
            throw e;
        }
    }
}
