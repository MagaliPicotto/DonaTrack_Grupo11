package com.notificaciones.servicioNotificaciones.service;

import org.springframework.stereotype.Service;

import com.notificaciones.servicioNotificaciones.models.Contacto;
import com.notificaciones.servicioNotificaciones.models.EstadoNotificacion;
import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.notificadores.Notificador;
import com.notificaciones.servicioNotificaciones.notificadores.NotificadorFactory;

@Service
public class NotificacionService {

    private final NotificadorFactory notificadorFactory;

    public NotificacionService(NotificadorFactory notificadorFactory) {
        this.notificadorFactory = notificadorFactory;
    }

    public Notificacion enviar(Notificacion notificacion) {
        notificacion.setEstado(EstadoNotificacion.PENDIENTE);

        Contacto contacto = notificacion.getDestinatario().getContacto();
        Notificador notificador = notificadorFactory.obtener(contacto.getTipo());
        notificador.enviarNotificacion(contacto.getDetalle(), notificacion.getTexto());

        notificacion.setEstado(EstadoNotificacion.ENVIADA);
        return notificacion;
    }
}
