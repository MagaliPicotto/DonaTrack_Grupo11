package com.notificaciones.servicioNotificaciones.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.notificadores.NotificadorFactory;

@Service
public class NotificacionService {
    private final NotificadorFactory notificadorFactory;
    private final List<Notificacion> notificacionesEnviadas;

    public NotificacionService() {
        this.notificadorFactory = new NotificadorFactory();
        this.notificacionesEnviadas = new ArrayList<>();
    }

    public void enviarNotificacion(String tipoContacto, String detalleContacto, String mensaje) {
        Notificacion notificacion = new Notificacion(tipoContacto, detalleContacto, mensaje);

        this.notificadorFactory.obtenerNotificador(notificacion.getContacto().getTipo())
            .enviarNotificacion(notificacion);

        this.notificacionesEnviadas.add(notificacion);
    }
}
