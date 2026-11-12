package com.logistica.servicio_logistica.camion.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import org.junit.jupiter.api.Test;

import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.repository.CamionRepository;

class GestorCamionesTest {

    private final CamionRepository repositorio = mock(CamionRepository.class);
    private final GestorCamiones gestor = new GestorCamiones(repositorio);

    @Test
    void agregar_guardaPatenteVolumenAlturaPesoYDisponibilidad() {
        Camion camion = new Camion("AA000AA", 10f, 2f, 1000f, true);
        when(repositorio.existsById("AA000AA")).thenReturn(false);
        when(repositorio.save(camion)).thenReturn(camion);

        Camion guardado = gestor.agregarCamion(camion);

        assertEquals("AA000AA", guardado.getPatente());
        assertEquals(10f, guardado.getVolumen());
        assertEquals(2f, guardado.getAltura());
        assertEquals(1000f, guardado.getPeso());
        assertTrue(guardado.estaDisponible());
    }

    @Test
    @SuppressWarnings("null") // any() devuelve null: es un matcher de Mockito
    void agregar_patenteRepetida_lanza() {
        when(repositorio.existsById("AA000AA")).thenReturn(true);

        assertThrows(IllegalStateException.class,
            () -> gestor.agregarCamion(new Camion("AA000AA", 10f, 2f, 1000f, true)));
        verify(repositorio, never()).save(any());
    }

    @Test
    void agregar_volumenCero_loGuarda() {
        Camion camion = new Camion("AA000AA", 0f, 0f, 0f, false);
        when(repositorio.existsById("AA000AA")).thenReturn(false);
        when(repositorio.save(camion)).thenReturn(camion);

        assertEquals(0f, gestor.agregarCamion(camion).getVolumen());
        verify(repositorio).save(camion);
    }
}
