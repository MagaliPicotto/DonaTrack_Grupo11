package com.notificaciones.servicio_notificaciones.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/notificaciones")
public class ControllerNotificacion {

    @PostMapping("/send")
    public String sendNotification() {
        return "Notificación enviada";
    }
}
