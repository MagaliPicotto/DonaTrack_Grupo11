package com.logistica.servicio_logistica.ruta.jobs;

import java.util.List;

import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GeneradorRuta;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InicializadorParaGenerador {
    private static final Logger log = LoggerFactory.getLogger(InicializadorParaGenerador.class);
    private final GeneradorRuta generadorRuta;

    public InicializadorParaGenerador(GeneradorRuta generadorRuta) {
        this.generadorRuta = generadorRuta;
    }

    // Cuando lo ejecuta el scheduler el resultado se ignora; el endpoint manual lo devuelve.
    @Scheduled(cron = "0 0 23 * * *", zone = "America/Argentina/Buenos_Aires")
    public List<Ruta> ejecutarGeneracionDeRutas() {
        log.info("Job de generación de rutas: inicio.");
        long inicio = System.currentTimeMillis();
        try {
            List<Ruta> rutas = generadorRuta.generarRuta();
            log.info("Job de generación de rutas: fin. Rutas generadas: {}. Duración: {} ms.",
                rutas == null ? 0 : rutas.size(), System.currentTimeMillis() - inicio);
            return rutas;
        } catch (RuntimeException e) {
            log.error("Job de generación de rutas: falló después de {} ms.", System.currentTimeMillis() - inicio, e);
            throw e;
        }
    }
}
