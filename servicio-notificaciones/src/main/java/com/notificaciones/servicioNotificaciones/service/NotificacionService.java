package com.notificaciones.servicioNotificaciones.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.notificaciones.servicioNotificaciones.models.Contacto;
import com.notificaciones.servicioNotificaciones.models.EstadoNotificacion;
import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.models.TipoContacto;
import com.notificaciones.servicioNotificaciones.notificadores.Notificador;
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
        TipoContacto tipo = Contacto.obtenerTipoContacto(tipoContacto);
        Contacto contacto = new Contacto(tipo, detalleContacto);
        Notificacion notificacion = new Notificacion(contacto, mensaje);
        notificacion.setEstado(EstadoNotificacion.PENDIENTE);

        Notificador notificador = notificadorFactory.obtenerNotificador(tipo);
        notificador.enviarNotificacion(notificacion);

        notificacion.setEstado(EstadoNotificacion.ENVIADA);
        notificacionesEnviadas.add(notificacion);
        return notificacion;
    }

    public List<Notificacion> getNotificacionesEnviadas() {
        return List.copyOf(notificacionesEnviadas);
    }
}
