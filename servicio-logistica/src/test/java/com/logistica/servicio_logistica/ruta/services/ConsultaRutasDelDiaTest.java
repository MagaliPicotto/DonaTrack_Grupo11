package com.logistica.servicio_logistica.ruta.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.logistica.servicio_logistica.camion.services.GestorUbicacionCamion;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.dto.RutaDelDiaDto;
import com.logistica.servicio_logistica.ruta.models.Ruta;

class ConsultaRutasDelDiaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 1);
    private static final double LAT_DEPOSITO = -34.659412;
    private static final double LON_DEPOSITO = -58.469109;

    private final GestorRuta gestorRuta = mock(GestorRuta.class);
    private final GestorEntregas gestorEntregas = mock(GestorEntregas.class);
    private final GestorUbicacionCamion ubicacion =
        new GestorUbicacionCamion(gestorRuta, gestorEntregas, LAT_DEPOSITO, LON_DEPOSITO);
    private final ConsultaRutasDelDia consulta = new ConsultaRutasDelDia(gestorRuta, gestorEntregas, ubicacion);

    private static Entrega entrega(String id, double latitud, double longitud, UUID... donaciones) {
        Direccion direccion = new Direccion();
        direccion.setLatitud(latitud);
        direccion.setLongitud(longitud);
        List<DonacionAsignada> carga = java.util.Arrays.stream(donaciones)
            .map(d -> new DonacionAsignada(d, 1f, 1f, 1f, direccion)).toList();
        Entrega entrega = new Entrega(carga, direccion, 1);
        ReflectionTestUtils.setField(entrega, "id", id);
        return entrega;
    }

    @Test
    void armaCadaRutaConSusParadasEnOrdenYLaUbicacionDelCamion() {
        UUID d1 = UUID.randomUUID();
        UUID d2 = UUID.randomUUID();
        UUID d3 = UUID.randomUUID();
        Entrega e1 = entrega("e1", -34.1, -58.1, d1, d2);
        Entrega e2 = entrega("e2", -34.2, -58.2, d3);
        e1.iniciarTraslado("AB123CD");
        e1.confirmarRecepcion(); // la primera parada ya se cerró: el camión está ahí
        e2.iniciarTraslado("AB123CD");
        when(gestorRuta.obtenerDelDia(HOY)).thenReturn(List.of(new Ruta("AB123CD", HOY, List.of("e1", "e2"))));
        when(gestorEntregas.buscarPorIds(any())).thenReturn(List.of(e2, e1));

        List<RutaDelDiaDto> rutas = consulta.rutasDelDia(HOY);

        assertEquals(1, rutas.size());
        RutaDelDiaDto ruta = rutas.get(0);
        assertEquals("AB123CD", ruta.patenteCamion());
        assertEquals(-34.1, ruta.latitudCamion());
        assertEquals(-58.1, ruta.longitudCamion());
        assertEquals(2, ruta.paradas().size());
        assertEquals(1, ruta.paradas().get(0).orden());
        assertEquals("e1", ruta.paradas().get(0).idEntrega());
        assertEquals("ENTREGADA", ruta.paradas().get(0).estado());
        assertEquals(List.of(d1, d2), ruta.paradas().get(0).idsDonaciones());
        assertEquals(-34.1, ruta.paradas().get(0).direccionEntrega().getLatitud());
        assertEquals("e2", ruta.paradas().get(1).idEntrega());
        assertEquals("EN_TRASLADO", ruta.paradas().get(1).estado());
    }

    @Test
    void buscaTodasLasEntregasDelDiaEnUnaSolaConsulta() {
        when(gestorRuta.obtenerDelDia(HOY)).thenReturn(List.of(
            new Ruta("CD456EF", HOY, List.of("e3")),
            new Ruta("AB123CD", HOY, List.of("e1", "e2"))));
        when(gestorEntregas.buscarPorIds(any())).thenReturn(List.of(
            entrega("e1", -34.1, -58.1), entrega("e2", -34.2, -58.2), entrega("e3", -34.3, -58.3)));

        List<RutaDelDiaDto> rutas = consulta.rutasDelDia(HOY);

        // Ordenadas por patente, y sin buscar entrega por entrega.
        assertEquals("AB123CD", rutas.get(0).patenteCamion());
        assertEquals("CD456EF", rutas.get(1).patenteCamion());
        verify(gestorEntregas, times(1)).buscarPorIds(List.of("e3", "e1", "e2"));
        verify(gestorEntregas, never()).buscarEntregaPorId(any());
        verify(gestorRuta, never()).obtenerRuta(any(), any());
    }

    @Test
    void sinEntregasCerradasElCamionEstaEnElDeposito() {
        when(gestorRuta.obtenerDelDia(HOY)).thenReturn(List.of(new Ruta("AB123CD", HOY, List.of("e1"))));
        when(gestorEntregas.buscarPorIds(any())).thenReturn(List.of(entrega("e1", -34.1, -58.1)));

        RutaDelDiaDto ruta = consulta.rutasDelDia(HOY).get(0);

        assertEquals(LAT_DEPOSITO, ruta.latitudCamion());
        assertEquals(LON_DEPOSITO, ruta.longitudCamion());
    }

    @Test
    void unaEntregaQueYaNoExisteQuedaComoParadaSinDatos() {
        when(gestorRuta.obtenerDelDia(HOY)).thenReturn(List.of(new Ruta("AB123CD", HOY, List.of("e1", "borrada"))));
        when(gestorEntregas.buscarPorIds(any())).thenReturn(List.of(entrega("e1", -34.1, -58.1)));

        RutaDelDiaDto.Parada parada = consulta.rutasDelDia(HOY).get(0).paradas().get(1);

        assertEquals(2, parada.orden());
        assertEquals("borrada", parada.idEntrega());
        assertNull(parada.direccionEntrega());
        assertNull(parada.estado());
        assertTrue(parada.idsDonaciones().isEmpty());
    }

    @Test
    void sinRutasEseDiaDevuelveUnaListaVacia() {
        when(gestorRuta.obtenerDelDia(HOY)).thenReturn(List.of());
        when(gestorEntregas.buscarPorIds(any())).thenReturn(List.of());

        assertTrue(consulta.rutasDelDia(HOY).isEmpty());
    }
}
