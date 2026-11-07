package com.logistica.servicio_logistica.camion.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.services.GestorCamiones;

class CamionControllerTest {

    private final GestorCamiones gestor = mock(GestorCamiones.class);
    private final CamionController controller = new CamionController(gestor);

    @Test
    void modificar_volumenCero_acepta() {
        Camion existente = new Camion("AA000AA", 10f, 2f, 1000f, true);
        when(gestor.buscarCamion("AA000AA")).thenReturn(existente);

        var respuesta = controller.modificarCamion("AA000AA", new Camion("AA000AA", 0f, 2f, 1000f, true));

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(0f, existente.getVolumen());
        verify(gestor).guardarCamion(existente);
    }

    @Test
    void modificar_medidaNegativa_responde400() {
        Camion existente = new Camion("AA000AA", 10f, 2f, 1000f, true);
        when(gestor.buscarCamion("AA000AA")).thenReturn(existente);

        var respuesta = controller.modificarCamion("AA000AA", new Camion("AA000AA", -1f, 2f, 1000f, true));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
        verify(gestor, never()).guardarCamion(existente);
    }

    @Test
    void modificar_patenteInexistente_responde404() {
        when(gestor.buscarCamion("ZZ999ZZ")).thenReturn(null);

        var respuesta = controller.modificarCamion("ZZ999ZZ", new Camion("ZZ999ZZ", 1f, 1f, 1f, true));

        assertEquals(HttpStatus.NOT_FOUND, respuesta.getStatusCode());
    }
}
