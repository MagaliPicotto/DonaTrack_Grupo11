package com.notificaciones.servicioNotificaciones.service;

import java.util.List;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.notificaciones.servicioNotificaciones.models.Contacto;
import com.notificaciones.servicioNotificaciones.models.EstadoNotificacion;
import com.notificaciones.servicioNotificaciones.models.Notificacion;
import com.notificaciones.servicioNotificaciones.notificadores.NotificadorFactory;
import com.notificaciones.servicioNotificaciones.repository.ContactoRepository;
import com.notificaciones.servicioNotificaciones.repository.NotificacionRepository;

@Service
public class NotificacionService {
    private static final Logger log = LoggerFactory.getLogger(NotificacionService.class);

    private final NotificadorFactory notificadorFactory;
    private final ContactoRepository contactos;
    private final NotificacionRepository notificaciones;

    public NotificacionService(
        NotificadorFactory notificadorFactory,
        ContactoRepository contactos,
        NotificacionRepository notificaciones
    ) {
        this.notificadorFactory = notificadorFactory;
        this.contactos = contactos;
        this.notificaciones = notificaciones;
    }

    /**
     * Guarda y envía la notificación. IllegalArgumentException si falta el tipo (o es inválido), el detalle del
     * contacto o el mensaje: el pedido es inválido y no tiene sentido reintentarlo.
     */
    public Notificacion enviarNotificacion(String tipoContacto, String detalleContacto, String mensaje) {
        if (detalleContacto == null || detalleContacto.isBlank()) {
            throw new IllegalArgumentException("El detalle del contacto es obligatorio.");
        }
        if (mensaje == null || mensaje.isBlank()) {
            throw new IllegalArgumentException("El mensaje es obligatorio.");
        }
        Contacto nuevo = new Contacto(tipoContacto, detalleContacto);
        Contacto contacto = contactos.findByTipoAndDetalle(nuevo.getTipo(), nuevo.getDetalle())
            .orElseGet(() -> contactos.save(nuevo));
        Notificacion notificacion = notificaciones.save(new Notificacion(contacto, mensaje));

        // Si el envío falla queda FALLIDA y no se relanza: relanzar hacía que Rabbit reencolara el mensaje para siempre.
        try {
            this.notificadorFactory.obtenerNotificador(contacto.getTipo())
                .enviarNotificacion(notificacion);
            notificacion.setEstado(EstadoNotificacion.ENVIADA);
            log.info("Notificación {} enviada por {}", notificacion.getId(), contacto.getTipo());
        } catch (RuntimeException e) {
            log.error("No se pudo enviar la notificación {} por {}: {}", notificacion.getId(), contacto.getTipo(),
                e.getCause() == null ? e.getClass().getSimpleName() : e.getCause().getClass().getSimpleName());
            notificacion.setEstado(EstadoNotificacion.FALLIDA);
        }
        return notificaciones.save(notificacion);
    }

    public List<Notificacion> getNotificacionesEnviadas() {
        return notificaciones.findByEstado(EstadoNotificacion.ENVIADA);
    }
}
