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

    @Test
    void generar_noLeDaOtraRutaAlCamionQueYaTieneUnaHoy() {
        Entrega entrega = entrega(1, 1f, 1f, 1f);
        when(gestorEntregas.buscarEntregasPendientes()).thenReturn(List.of(entrega));
        when(gestorCamiones.buscarCamionesDisponibles()).thenReturn(List.of(
            camion("AA000AA", 100f, 100f, 100f),
            camion("BB111BB", 100f, 100f, 100f)
        ));
        when(gestorRuta.obtenerRuta(org.mockito.ArgumentMatchers.eq("AA000AA"), any()))
            .thenReturn(new Ruta("AA000AA", java.time.LocalDate.now(), List.of("x")));

        List<Ruta> rutas = generador.generarRuta();

        assertEquals(1, rutas.size());
        assertEquals("BB111BB", rutas.get(0).getPatenteCamion());
    }

    @Test
    void generar_siElOptimizadorFalla_ordenaPorCercania() {
        when(rutaOptima.obtenerRutaOptima(anyList(), any())).thenThrow(new RuntimeException("403"));
        Entrega lejos = entregaEn(1, -34.90, -57.95);
        Entrega cerca = entregaEn(2, -34.63, -58.46);
        when(gestorEntregas.buscarEntregasPendientes()).thenReturn(List.of(lejos, cerca));
        when(gestorCamiones.buscarCamionesDisponibles()).thenReturn(List.of(camion("AA000AA", 100f, 100f, 100f)));

        List<Ruta> rutas = generador.generarRuta();

        assertEquals(1, rutas.size());
        assertEquals(List.of(cerca.getId(), lejos.getId()), rutas.get(0).getIdsEntregas());
    }

    @Test
    void generar_dosEntregasALaMismaDireccion_vanLasDos() {
        Entrega vieja = entregaEn(1, -34.60, -58.41);
        Entrega nueva = entregaEn(1, -34.60, -58.41);
        org.springframework.test.util.ReflectionTestUtils.setField(nueva, "id", "e1-nueva");
        when(gestorEntregas.buscarEntregasPendientes()).thenReturn(List.of(vieja, nueva));
        when(gestorCamiones.buscarCamionesDisponibles()).thenReturn(List.of(camion("AA000AA", 100f, 100f, 100f)));

        List<Ruta> rutas = generador.generarRuta();

        assertEquals(List.of("e1", "e1-nueva"), rutas.get(0).getIdsEntregas());
    }

    private static Entrega entregaEn(int numero, double latitud, double longitud) {
        Direccion direccion = new Direccion("Calle", numero, "CABA", "CABA", "Argentina", "", "1000");
        direccion.setLatitud(latitud);
        direccion.setLongitud(longitud);
        Entrega entrega = new Entrega(List.of(new DonacionAsignada(1f, 1f, 1f, direccion)), direccion, 1);
        org.springframework.test.util.ReflectionTestUtils.setField(entrega, "id", "e" + numero);
        return entrega;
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
