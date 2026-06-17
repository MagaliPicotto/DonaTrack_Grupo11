package com.notificaciones.servicioNotificaciones.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.service.NotificacionService;

@RestController
@RequestMapping("/notificaciones")
public class ControllerNotificacion {

    private final NotificacionService notificacionService;

    public ControllerNotificacion(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @PostMapping
    public Notificacion enviar(@RequestBody Notificacion notificacion) {
        return notificacionService.enviar(notificacion);
    }
}
