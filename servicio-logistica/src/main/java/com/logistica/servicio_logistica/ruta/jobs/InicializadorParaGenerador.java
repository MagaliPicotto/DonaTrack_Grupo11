package com.logistica.servicio_logistica.ruta.jobs;

import java.util.List;

import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GeneradorRuta;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Component
public class InicializadorParaGenerador {
    private final GeneradorRuta generadorRuta;

    public InicializadorParaGenerador(GeneradorRuta generadorRuta) {
        this.generadorRuta = generadorRuta;
    }

    // Cuando lo ejecuta el scheduler el resultado se ignora; el endpoint manual lo devuelve.
    @Scheduled(cron = "0 0 23 * * *", zone = "America/Argentina/Buenos_Aires")
    public List<Ruta> ejecutarGeneracionDeRutas() {
        return generadorRuta.generarRuta();
    }
}
