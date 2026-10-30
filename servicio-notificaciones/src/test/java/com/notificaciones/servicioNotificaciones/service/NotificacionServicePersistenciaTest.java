package com.notificaciones.servicioNotificaciones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import com.notificaciones.servicioNotificaciones.models.EstadoNotificacion;
import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.notificadores.NotificadorMail;
import com.notificaciones.servicioNotificaciones.repository.ContactoRepository;
import com.notificaciones.servicioNotificaciones.repository.NotificacionRepository;

@SpringBootTest
@ActiveProfiles("test")
class NotificacionServicePersistenciaTest {

    @Autowired
    private NotificacionService service;

    @Autowired
    private ContactoRepository contactos;

    @Autowired
    private NotificacionRepository notificaciones;

    // Sin mandar mails de verdad.
    @MockitoBean
    private NotificadorMail notificadorMail;

    @BeforeEach
    void limpiar() {
        notificaciones.deleteAll();
        contactos.deleteAll();
    }

    @Test
    void lasNotificacionesAlMismoContactoCompartenElContacto() {
        service.enviarNotificacion("MAIL", "ana@mail.com", "Tu donación fue entregada con éxito. Fecha: 2026-10-30, camión: AB123CD.");
        service.enviarNotificacion("mail", "ana@mail.com", "Completaste la misión Primer gran aporte");

        assertEquals(1, contactos.count());
        assertEquals(2, notificaciones.count());
        assertEquals(2, service.getNotificacionesEnviadas().size());
    }

    @Test
    void siElEnvioFallaQuedaFallidaSinLanzarExcepcion() {
        doThrow(new RuntimeException("SMTP caído")).when(notificadorMail).enviarNotificacion(any());

        Notificacion notificacion = service.enviarNotificacion("MAIL", "ana@mail.com", "Hola");

        assertEquals(EstadoNotificacion.FALLIDA, notificacion.getEstado());
        assertEquals(EstadoNotificacion.FALLIDA, notificaciones.findById(notificacion.getId()).orElseThrow().getEstado());
    }
}
