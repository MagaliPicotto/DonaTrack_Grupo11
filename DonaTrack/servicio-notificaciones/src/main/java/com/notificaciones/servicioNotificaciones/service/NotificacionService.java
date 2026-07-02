package com.notificaciones.servicioNotificaciones.service;

import org.springframework.stereotype.Service;

import com.notificaciones.servicioNotificaciones.models.Contacto;
import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.notificadores.NotificadorFactory;

@Service
public class NotificacionService {
    private final NotificadorFactory notificadorFactory;

    public NotificacionService() {
        this.notificadorFactory = new NotificadorFactory();
    }

    public void enviarNotificacion(String tipoContacto, String detalleContacto, String mensaje) {
        Notificacion notificacion = new Notificacion(tipoContacto, detalleContacto, mensaje);

        this.notificadorFactory.obtenerNotificador(notificacion.getContacto().getTipo())
            .enviarNotificacion(notificacion);
    }
}
