package com.donatrack.cliente.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import com.donatrack.cliente.web.admin.AdminDatos.ParadaRuta;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;

/** El camión del mapa está en la parada a la que llegó el chofer y las recorridas se marcan, aunque la entidad no haya confirmado. */
class RutaMapaCamionTest {

    private static final double DEPOSITO_LAT = -34.63;
    private static final double DEPOSITO_LON = -58.46;

    private static RutaDetalle ruta(int paradaActual, LocalDateTime fin) {
        List<ParadaRuta> paradas = List.of(
                new ParadaRuta(1, "San Martín 2800, Tres de Febrero", "Escuela", "EN_TRASLADO", 1, -34.60, -58.56),
                new ParadaRuta(2, "Vergara 2100, Hurlingham", "Comedor", "EN_TRASLADO", 1, -34.59, -58.64),
                new ParadaRuta(3, "Perón 1500, San Miguel", "Centro", "EN_TRASLADO", 3, -34.54, -58.71));
        return new RutaDetalle("AF456DE", LocalDate.of(2026, 12, 3), paradas, DEPOSITO_LAT, DEPOSITO_LON, "ch",
                LocalDateTime.of(2026, 12, 3, 22, 1), paradaActual, fin);
    }

    @SuppressWarnings("unchecked")
    private static List<Boolean> recorridas(Map<String, Object> mapa) {
        return ((List<Map<String, Object>>) mapa.get("paradas")).stream().map(p -> (Boolean) p.get("recorrida")).toList();
    }

    @Test
    void sinLlegarANingunaElCamionSigueEnElDeposito() {
        Map<String, Object> mapa = AdminRutasController.paraMapa(ruta(0, null));
        assertEquals(DEPOSITO_LAT, mapa.get("latitud"));
        assertEquals(false, mapa.get("camionEnParada"));
        assertEquals(List.of(false, false, false), recorridas(mapa));
        // El 0 del mapa: el depósito de donde sale el camión.
        assertEquals(List.of(-34.659412, -58.469109), mapa.get("deposito"));
    }

    @Test
    void enLaSegundaElCamionEstaEnLaSegunda() {
        Map<String, Object> mapa = AdminRutasController.paraMapa(ruta(2, null));
        assertEquals(-34.59, mapa.get("latitud"));
        assertEquals(-58.64, mapa.get("longitud"));
        assertEquals(true, mapa.get("camionEnParada"));
        assertEquals(List.of(true, true, false), recorridas(mapa));
    }

    @Test
    void conElRecorridoTerminadoElCamionEstaEnLaUltimaYTodasEstanRecorridas() {
        Map<String, Object> mapa = AdminRutasController.paraMapa(ruta(3, LocalDateTime.of(2026, 12, 3, 23, 2)));
        assertEquals(-34.54, mapa.get("latitud"));
        assertEquals(List.of(true, true, true), recorridas(mapa));
    }
}
