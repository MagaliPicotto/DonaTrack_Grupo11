package com.notificaciones.servicioNotificaciones.controller;

import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.http.ResponseEntity;

import com.notificaciones.servicioNotificaciones.dtos.NotificacionDto;
import com.notificaciones.servicioNotificaciones.responses.NotificacionResponse;
import com.notificaciones.servicioNotificaciones.models.Notificacion;

@RestController
@RequestMapping("/notificaciones")
public class ControllerNotificacion {
    public ControllerNotificacion() {}

    @PostMapping
    public ResponseEntity<NotificacionResponse> enviar(@RequestBody NotificacionDto notificacionDto) {
        Notificacion notificacion = new Notificacion(notificacionDto.getIdDestinatario(), notificacionDto.getMensaje());
        
        NotificacionResponse response = new NotificacionResponse(notificacion);
        return ResponseEntity.ok(response);
    }
}
