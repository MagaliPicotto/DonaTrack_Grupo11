package com.logistica.servicio_logistica.donacionAsignada.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;
import com.logistica.servicio_logistica.entrega.models.Entrega;

class InicializadorCargaDonacionesTest {

    @Test
    void ejecutar_delegaLaCarga() {
        GestorDonaciones gestor = mock(GestorDonaciones.class);
        List<Entrega> entregas = List.of(mock(Entrega.class));
        when(gestor.cargarDonacionesParaEntregar()).thenReturn(entregas);

        List<Entrega> resultado = new inicializadorCargaDonaciones(gestor).ejecutarCargaDonaciones();

        assertEquals(entregas, resultado);
        verify(gestor).cargarDonacionesParaEntregar();
    }
}
