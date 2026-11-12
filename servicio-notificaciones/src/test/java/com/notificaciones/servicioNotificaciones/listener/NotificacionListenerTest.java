package com.notificaciones.servicioNotificaciones.listener;

import org.springframework.amqp.AmqpRejectAndDontRequeueException;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import org.junit.jupiter.api.Test;

import com.notificaciones.servicioNotificaciones.dtos.NotificacionDto;
import com.notificaciones.servicioNotificaciones.service.NotificacionService;

class NotificacionListenerTest {

    private final NotificacionService servicio = mock(NotificacionService.class);
    private final NotificacionListener listener = new NotificacionListener(servicio);

    @Test
    void recibir_delegaTipoDetalleYMensaje() {
        listener.recibirNotificacion(new NotificacionDto("MAIL", "ana@mail.com", "hola"));

        verify(servicio).enviarNotificacion("MAIL", "ana@mail.com", "hola");
    }

    @Test
    void recibir_mensajeInvalido_seDescartaSinReencolar() {
        doThrow(new IllegalArgumentException("El tipo de contacto es obligatorio")).when(servicio)
            .enviarNotificacion(null, "ana@mail.com", "hola");

        assertThrows(AmqpRejectAndDontRequeueException.class,
            () -> listener.recibirNotificacion(new NotificacionDto(null, "ana@mail.com", "hola")));
    }

    @Test
    void recibir_siElServicioFalla_laExcepcionSale() {
        doThrow(new RuntimeException("cola")).when(servicio)
            .enviarNotificacion("MAIL", "ana@mail.com", "hola");

        assertThrows(RuntimeException.class,
            () -> listener.recibirNotificacion(new NotificacionDto("MAIL", "ana@mail.com", "hola")));
    }
}
