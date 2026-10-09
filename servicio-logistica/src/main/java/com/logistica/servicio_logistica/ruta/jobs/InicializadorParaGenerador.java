package com.logistica.servicio_logistica.ruta.jobs;

import com.logistica.servicio_logistica.ruta.services.GeneradorRuta;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InicializadorParaGenerador {
    private final GeneradorRuta generadorRuta;

    public InicializadorParaGenerador(GeneradorRuta generadorRuta) {
        this.generadorRuta = generadorRuta;
    }

    @Scheduled(cron = "0 0 23 * * *", zone = "America/Argentina/Buenos_Aires")
    public void ejecutarGeneracionDeRutas() {
        generadorRuta.generarRuta();
    }
} 