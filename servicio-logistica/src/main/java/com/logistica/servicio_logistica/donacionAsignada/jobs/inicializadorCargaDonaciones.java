package com.logistica.servicio_logistica.donacionAsignada.jobs;

import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;
import com.logistica.servicio_logistica.entrega.models.Entrega;

@Component
public class inicializadorCargaDonaciones {
    private final GestorDonaciones gestorDonaciones;

    public inicializadorCargaDonaciones(GestorDonaciones gestorDonaciones) {
        this.gestorDonaciones = gestorDonaciones;
    }

    // Cuando lo ejecuta el scheduler el resultado se ignora; el endpoint manual lo devuelve.
    @Scheduled(cron = "0 0 22 * * *", zone = "America/Argentina/Buenos_Aires")
    public List<Entrega> ejecutarCargaDonaciones() {
        return this.gestorDonaciones.cargarDonacionesParaEntregar();
    }
}
