package com.logistica.servicio_logistica.entrega.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.List;

import org.junit.jupiter.api.Test;

class EntregaTest {

    @Test
    void iniciarTraslado_guardaPatenteYPasaAEnTraslado() {
        Entrega entrega = new Entrega(List.of(), null, 1);

        entrega.iniciarTraslado("AB123CD");

        assertEquals("AB123CD", entrega.getPatenteCamion());
        assertEquals(Estado.EN_TRASLADO, entrega.getEstadoActual());
    }

    @Test
    void marcarComoPendiente_limpiaPatente() {
        Entrega entrega = new Entrega(List.of(), null, 1);
        entrega.iniciarTraslado("AB123CD");
        entrega.marcarComoNoRecibida();

        entrega.marcarComoPendiente();

        assertNull(entrega.getPatenteCamion());
        assertEquals(Estado.PENDIENTE, entrega.getEstadoActual());
    }
}
