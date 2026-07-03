package com.notificaciones.servicioNotificaciones.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.notificaciones.servicioNotificaciones.dtos.NotificacionDto;
import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.responses.NotificacionResponse;
import com.notificaciones.servicioNotificaciones.service.NotificacionService;

@RestController
@RequestMapping("/notificaciones")
public class ControllerNotificacion {
    private final NotificacionService notificacionService;

    public ControllerNotificacion() {
        this.notificacionService = new NotificacionService();
    }

    @PostMapping
    public ResponseEntity<NotificacionResponse> enviar(@RequestBody NotificacionDto notificacionDto) {
        Notificacion notificacion = new Notificacion(notificacionDto.getIdDestinatario(), notificacionDto.getMensaje());
        notificacion = this.notificacionService.enviar(notificacion);

        NotificacionResponse response = new NotificacionResponse(notificacion);
        return ResponseEntity.ok(response);
    }
}
