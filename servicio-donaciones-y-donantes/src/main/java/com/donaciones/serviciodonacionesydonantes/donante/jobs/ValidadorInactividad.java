package com.donaciones.serviciodonacionesydonantes.donante.jobs;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

@Component
public class ValidadorInactividad {

    private static final Logger log = LoggerFactory.getLogger(ValidadorInactividad.class);

    private final DonanteService donanteService;
    private final GestorDonaciones gestorDonaciones;
    private final NotificacionClient notificacionClient;

    @Value("${app.inactividad.dias}")
    private int diasInactividad;

    public ValidadorInactividad(DonanteService donanteService, GestorDonaciones gestorDonaciones,
            NotificacionClient notificacionClient) {
        this.donanteService = donanteService;
        this.gestorDonaciones = gestorDonaciones;
        this.notificacionClient = notificacionClient;
    }

    @Scheduled(cron = "${app.inactividad.cron}")
    public void validarDonantes() {
        long inicio = System.currentTimeMillis();
        log.info("Job ValidadorInactividad: inicio ({} días de inactividad)", diasInactividad);
        int revisados = 0;
        int notificados = 0;
        int errores = 0;
        // La BD filtra por inactividad y por no notificado; "tiene donaciones" se consulta al repositorio.
        for (Donante donante : donanteService.buscarInactivosSinNotificar(diasInactividad)) {
            revisados++;
            if (!gestorDonaciones.donanteTieneDonaciones(donante)) {
                continue;
            }

            try {
                String mensaje = "Hace más de " + diasInactividad
                        + " días que no realizás una donación. ¡Tu ayuda puede hacer la diferencia!";

                if (!donante.notificar(notificacionClient, mensaje)) {
                    continue;
                }
                donante.setNotificadoPorInactividad(true);
                donanteService.guardar(donante);
                notificados++;
            } catch (RuntimeException e) {
                errores++;
                log.warn("No se pudo notificar por inactividad al donante {}: {}", donante.getId(),
                        e.getClass().getSimpleName());
            }
        }
        log.info("Job ValidadorInactividad: fin en {} ms; {} inactivos revisados, {} notificados, {} con error",
                System.currentTimeMillis() - inicio, revisados, notificados, errores);
    }
}
