package com.notificaciones.servicioNotificaciones.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.notificaciones.servicioNotificaciones.dtos.NotificacionDto;
import com.notificaciones.servicioNotificaciones.models.EstadoNotificacion;
import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.responses.NotificacionResponse;
import com.notificaciones.servicioNotificaciones.service.NotificacionService;

@RestController
@RequestMapping("/notificaciones")
public class ControllerNotificacion {
    private final NotificacionService notificacionService;

    public ControllerNotificacion(NotificacionService notificacionService) {
        this.notificacionService = notificacionService;
    }

    @PostMapping
    public ResponseEntity<NotificacionResponse> enviar(@RequestBody NotificacionDto notificacionDto) {
        Notificacion notificacion = this.notificacionService.enviarNotificacion(
            notificacionDto.getTipoContacto(),
            notificacionDto.getDetalleContacto(),
            notificacionDto.getMensaje()
        );

        if (notificacion.getEstado() == EstadoNotificacion.FALLIDA) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY).build();
        }
        return ResponseEntity.ok(new NotificacionResponse(notificacion));
    }
}
