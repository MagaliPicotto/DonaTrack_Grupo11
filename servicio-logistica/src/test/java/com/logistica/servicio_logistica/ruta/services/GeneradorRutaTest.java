package com.logistica.servicio_logistica.ruta.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.services.GestorCamiones;
import com.logistica.servicio_logistica.conexiones.RutaOptimaClient;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.models.Ruta;

class GeneradorRutaTest {

    private final GestorEntregas gestorEntregas = mock(GestorEntregas.class);
    private final GestorCamiones gestorCamiones = mock(GestorCamiones.class);
    private final GestorRuta gestorRuta = mock(GestorRuta.class);
    private final RutaOptimaClient rutaOptima = mock(RutaOptimaClient.class);
    private final GeneradorRuta generador = new GeneradorRuta(gestorEntregas, gestorCamiones, gestorRuta, rutaOptima);

    @BeforeEach
    void elOrdenEsElDeEntrada() {
        when(rutaOptima.obtenerRutaOptima(anyList(), any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void generar_enElLimiteDePesoVolumenYAltura_entra() {
        Entrega entrega = entrega(1, 10f, 10f, 10f);
        when(gestorEntregas.buscarEntregasPendientes()).thenReturn(List.of(entrega));
        when(gestorCamiones.buscarCamionesDisponibles()).thenReturn(List.of(camion("AA000AA", 10f, 10f, 10f)));

        List<Ruta> rutas = generador.generarRuta();

        assertEquals(1, rutas.size());
        assertEquals("AA000AA", rutas.get(0).getPatenteCamion());
        assertTrue(entrega.isEnrutada());
    }

    @Test
    void generar_pesoDeMas_noEntra() {
        assertNoEntra(entrega(1, 10f, 10f, 11f));
    }

    @Test
    void generar_volumenDeMas_noEntra() {
        assertNoEntra(entrega(1, 11f, 10f, 10f));
    }

    @Test
    void generar_alturaDeMas_noEntra() {
        assertNoEntra(entrega(1, 10f, 11f, 10f));
    }

    @Test
    void generar_laQueNoEntra_pasaAlCamionSiguiente() {
        Entrega primera = entrega(1, 1f, 1f, 10f);
        Entrega segunda = entrega(2, 1f, 1f, 10f);
        when(gestorEntregas.buscarEntregasPendientes()).thenReturn(List.of(primera, segunda));
        when(gestorCamiones.buscarCamionesDisponibles()).thenReturn(List.of(
            camion("AA000AA", 100f, 100f, 10f),
            camion("BB111BB", 100f, 100f, 10f)
        ));

        List<Ruta> rutas = generador.generarRuta();

        assertEquals(2, rutas.size());
        assertEquals("AA000AA", rutas.get(0).getPatenteCamion());
        assertEquals("BB111BB", rutas.get(1).getPatenteCamion());
        assertTrue(primera.isEnrutada());
        assertTrue(segunda.isEnrutada());
    }

    private void assertNoEntra(Entrega entrega) {
        when(gestorEntregas.buscarEntregasPendientes()).thenReturn(List.of(entrega));
        when(gestorCamiones.buscarCamionesDisponibles()).thenReturn(List.of(camion("AA000AA", 10f, 10f, 10f)));

        assertTrue(generador.generarRuta().isEmpty());
        assertFalse(entrega.isEnrutada());
        verify(gestorEntregas, never()).guardarEntrega(any());
    }

    private Camion camion(String patente, float volumen, float altura, float peso) {
        return new Camion(patente, volumen, altura, peso, true);
    }

    private Entrega entrega(int numero, float volumen, float altura, float peso) {
        Direccion direccion = new Direccion("Calle", numero, "CABA", "CABA", "Argentina", "", "1000");
        return new Entrega(List.of(new DonacionAsignada(volumen, altura, peso, direccion)), direccion, 1);
    }
}
