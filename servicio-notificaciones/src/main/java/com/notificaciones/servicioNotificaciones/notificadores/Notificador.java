package com.notificaciones.servicioNotificaciones.notificadores;

import com.notificaciones.servicioNotificaciones.models.Notificacion;

public abstract class Notificador {

    public abstract void enviarNotificacion(Notificacion notificacion);
}
