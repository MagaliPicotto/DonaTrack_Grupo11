package com.donaciones.serviciodonacionesydonantes.donante.jobs;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;

@Component
public class ValidadorInactividad {
    private DonanteService gestorDonantes;
    private int limiteInactividad;

    public ValidadorInactividad(DonanteService gestorDonantes) {
        this.gestorDonantes = gestorDonantes;
        this.limiteInactividad = 20;
    }

    @Scheduled(cron = "0 30 0 * * *")
    public void validarDonantes() {
        gestorDonantes.obtenerDonantes().forEach(donante -> {
            donante.verificarInactividad(limiteInactividad);
        });
    }

}