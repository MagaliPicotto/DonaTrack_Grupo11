package com.notificaciones.servicioNotificaciones.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class NotificacionTest {

    @Test
    void alta_nacePendienteConContactoYMensaje() {
        Notificacion notificacion = new Notificacion("MAIL", "ana@mail.com", "hola");

        assertEquals(EstadoNotificacion.PENDIENTE, notificacion.getEstado());
        assertEquals(TipoContacto.MAIL, notificacion.getContacto().getTipo());
        assertEquals("ana@mail.com", notificacion.getContacto().getDetalle());
        assertEquals("hola", notificacion.getMensaje());
    }

    @Test
    void alta_mailEnMinuscula_esMail() {
        Notificacion notificacion = new Notificacion("mail", "ana@mail.com", "hola");

        assertEquals(TipoContacto.MAIL, notificacion.getContacto().getTipo());
    }

    @Test
    void alta_tipoDesconocido_lanza() {
        assertThrows(IllegalArgumentException.class, () -> new Notificacion("fax", "123", "hola"));
    }

    @Test
    void alta_sinTipo_lanzaIllegalArgumentEnVezDeNullPointer() {
        assertThrows(IllegalArgumentException.class, () -> new Notificacion(null, "123", "hola"));
    }
}
