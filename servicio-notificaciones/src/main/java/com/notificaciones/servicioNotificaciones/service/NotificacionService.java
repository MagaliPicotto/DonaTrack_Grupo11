package com.notificaciones.servicioNotificaciones.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.notificaciones.servicioNotificaciones.models.EstadoNotificacion;
import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.notificadores.NotificadorFactory;

@Service
public class NotificacionService {
    private final NotificadorFactory notificadorFactory;
    private final List<Notificacion> notificacionesEnviadas;

    public NotificacionService(NotificadorFactory notificadorFactory) {
        this.notificadorFactory = notificadorFactory;
        this.notificacionesEnviadas = new ArrayList<>();
    }

    public Notificacion enviarNotificacion(String tipoContacto, String detalleContacto, String mensaje) {
        Notificacion notificacion = new Notificacion(tipoContacto, detalleContacto, mensaje);

        this.notificadorFactory.obtenerNotificador(notificacion.getContacto().getTipo())
            .enviarNotificacion(notificacion);

        notificacion.setEstado(EstadoNotificacion.ENVIADA);
        this.notificacionesEnviadas.add(notificacion);
        return notificacion;
    }

    public List<Notificacion> getNotificacionesEnviadas() {
        return List.copyOf(this.notificacionesEnviadas);
    }
}
