package com.notificaciones.servicioNotificaciones.controller;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.notificaciones.servicioNotificaciones.dtos.NotificacionDto;
import com.notificaciones.servicioNotificaciones.service.NotificacionService;

@RestController
@RequestMapping("/notificaciones")
public class ControllerNotificacion {
    private final NotificacionService notificacionService;

    public ControllerNotificacion() {
        this.notificacionService = new NotificacionService();
    }

    @PostMapping
    public ResponseEntity<String> enviar(@RequestBody NotificacionDto notificacionDto) {
        this.notificacionService.enviarNotificacion(
            notificacionDto.getTipoContacto(),
            notificacionDto.getDetalleContacto(),
            notificacionDto.getMensaje()
        );

        return ResponseEntity.ok("Notificación enviada correctamente");
    }
}
