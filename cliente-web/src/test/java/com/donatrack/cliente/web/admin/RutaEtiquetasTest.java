package com.donatrack.cliente.web.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.donatrack.cliente.web.admin.AdminDatos.ParadaRuta;
import com.donatrack.cliente.web.admin.AdminDatos.RutaDetalle;

/** Etiquetas de la ruta: «Esperando confirmaciones» y paradas «Reprogramada» (devueltas al depósito). */
class RutaEtiquetasTest {

    private static ParadaRuta parada(int orden, String estado) {
        return new ParadaRuta(orden, "Dir " + orden, "Entidad " + orden, estado, 1, null, null);
    }

    private static RutaDetalle ruta(LocalDate fecha, int paradaActual, LocalDateTime fin, ParadaRuta... paradas) {
        return new RutaDetalle("AF456DE", fecha, List.of(paradas), null, null, "ch",
                fecha.atTime(8, 0), paradaActual, fin);
    }

    @Test
    void terminadaConParadasSinCerrar_esperandoConfirmaciones_yLaDevueltaEsReprogramada() {
        LocalDate ayer = LocalDate.now().minusDays(1);
        ParadaRuta devuelta = parada(1, "PENDIENTE");
        ParadaRuta sinConfirmar = parada(2, "EN_TRASLADO");
        RutaDetalle r = ruta(ayer, 2, ayer.atTime(12, 0), devuelta, sinConfirmar, parada(3, "ENTREGADA"));

        assertEquals("Esperando confirmaciones", r.estado());
        assertEquals("warning", r.estadoTono());
        assertEquals("Reprogramada", r.etiquetaPara(devuelta));
        assertEquals("info", r.tonoPara(devuelta));
        assertEquals("Pendiente de confirmación de entrega", r.etiquetaPara(sinConfirmar));
    }

    @Test
    void todasCerradas_terminada() {
        LocalDate hoy = LocalDate.now();
        RutaDetalle r = ruta(hoy, 1, hoy.atTime(12, 0), parada(1, "ENTREGADA"), parada(2, "NO_RECIBIDA"));
        assertEquals("Terminada", r.estado());
    }

    @Test
    void rutaDeHoySinSalir_lasPendientesSiguenPendientes() {
        LocalDate hoy = LocalDate.now();
        ParadaRuta p = parada(1, "PENDIENTE");
        RutaDetalle r = new RutaDetalle("AF456DE", hoy, List.of(p), null, null);
        assertEquals("Sin iniciar", r.estado());
        assertEquals("Pendiente", r.etiquetaPara(p));
    }
}
