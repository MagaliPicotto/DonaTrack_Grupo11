package com.logistica.servicio_logistica.donacionAsignada.jobs;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;

@Component
public class inicializadorCargaDonaciones {
    private final GestorDonaciones gestorDonaciones;

    public inicializadorCargaDonaciones(GestorDonaciones gestorDonaciones) {
        this.gestorDonaciones = gestorDonaciones;
    }

    @Scheduled(cron = "0 30 0 * * *")
    public void ejecutarCargaDonaciones() {
        this.gestorDonaciones.cargarDonacionesParaEntregar();
    }
}
