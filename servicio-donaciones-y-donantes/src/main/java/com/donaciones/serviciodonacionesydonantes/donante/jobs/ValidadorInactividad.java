package com.donaciones.serviciodonacionesydonantes.donante.jobs;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;

@Component
public class ValidadorInactividad {

    private final DonanteService donanteService;
    private final NotificacionClient notificacionClient;

    @Value("${app.inactividad.dias}")
    private int diasInactividad;

    public ValidadorInactividad(DonanteService donanteService, NotificacionClient notificacionClient) {
        this.donanteService = donanteService;
        this.notificacionClient = notificacionClient;
    }

    @Scheduled(cron = "${app.inactividad.cron}")
    public void validarDonantes() {
        for (Donante donante : donanteService.obtenerDonantes()) {
            if (!donante.debeNotificarInactividad(diasInactividad)) {
                continue;
            }

            Contacto contacto = donante.getPersona().obtenerContactoPredeterminado();
            if (contacto == null) {
                continue;
            }

            try {
                String mensaje = "Hace más de " + diasInactividad
                        + " días que no realizás una donación. ¡Tu ayuda puede hacer la diferencia!";

                notificacionClient.enviarNotificacion(contacto, mensaje);
                donante.setNotificadoPorInactividad(true);
            } catch (RuntimeException e) {
            }
        }
    }
}
