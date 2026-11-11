package com.logistica.servicio_logistica.camion.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.test.util.ReflectionTestUtils;

import com.logistica.servicio_logistica.camion.dto.UbicacionCamionDto;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;

class GestorUbicacionCamionTest {

    private static final LocalDate HOY = LocalDate.of(2026, 11, 11);
    private static final String PATENTE = "AB123CD";

    private final GestorRuta gestorRuta = mock(GestorRuta.class);
    private final GestorEntregas gestorEntregas = mock(GestorEntregas.class);
    private final GestorUbicacionCamion gestor =
        new GestorUbicacionCamion(gestorRuta, gestorEntregas, -34.659412, -58.469109);

    private Entrega entrega(String id, Double latitud, Double longitud) {
        Direccion direccion = new Direccion();
        direccion.setLatitud(latitud);
        direccion.setLongitud(longitud);
        Entrega entrega = new Entrega(List.of(), direccion, 1);
        ReflectionTestUtils.setField(entrega, "id", id);
        when(gestorEntregas.buscarEntregaPorId(id)).thenReturn(entrega);
        return entrega;
    }

    private void rutaConEntregas(String... ids) {
        when(gestorRuta.obtenerRuta(PATENTE, HOY)).thenReturn(new Ruta(PATENTE, HOY, List.of(ids)));
    }

    private void assertDeposito(UbicacionCamionDto ubicacion) {
        assertEquals(-34.659412, ubicacion.latitud());
        assertEquals(-58.469109, ubicacion.longitud());
    }

    @Test
    void sinRutaEnLaFecha_devuelveElDeposito() {
        when(gestorRuta.obtenerRuta(PATENTE, HOY)).thenReturn(null);

        assertDeposito(gestor.ubicar(PATENTE, HOY));
    }

    @Test
    void sinEntregasCerradas_devuelveElDeposito() {
        Entrega pendiente = entrega("e1", -34.1, -58.1);
        Entrega enTraslado = entrega("e2", -34.2, -58.2);
        enTraslado.iniciarTraslado(PATENTE);
        rutaConEntregas("e1", "e2");

        assertDeposito(gestor.ubicar(PATENTE, HOY));
    }

    @Test
    void devuelveLaUltimaCerradaSegunElOrdenDeLaRuta_entregadaONoRecibida() {
        Entrega e1 = entrega("e1", -34.1, -58.1);
        e1.iniciarTraslado(PATENTE);
        e1.confirmarRecepcion();
        Entrega e2 = entrega("e2", -34.2, -58.2);
        e2.iniciarTraslado(PATENTE);
        e2.marcarComoNoRecibida();
        Entrega e3 = entrega("e3", -34.3, -58.3);
        e3.iniciarTraslado(PATENTE);
        rutaConEntregas("e1", "e2", "e3");

        var ubicacion = gestor.ubicar(PATENTE, HOY);

        assertEquals(-34.2, ubicacion.latitud());
        assertEquals(-58.2, ubicacion.longitud());
    }

    @Test
    void entregaCerradaSinCoordenadas_seSaltaALaAnterior() {
        Entrega e1 = entrega("e1", -34.1, -58.1);
        e1.iniciarTraslado(PATENTE);
        e1.confirmarRecepcion();
        Entrega e2 = entrega("e2", null, null);
        e2.iniciarTraslado(PATENTE);
        e2.confirmarRecepcion();
        rutaConEntregas("e1", "e2");

        var ubicacion = gestor.ubicar(PATENTE, HOY);

        assertEquals(-34.1, ubicacion.latitud());
        assertEquals(-58.1, ubicacion.longitud());
    }

    @Test
    void entregaCerradaQueVolvioAPendiente_noCuenta() {
        Entrega e1 = entrega("e1", -34.1, -58.1);
        e1.iniciarTraslado(PATENTE);
        e1.marcarComoNoRecibida();
        e1.marcarComoPendiente();
        rutaConEntregas("e1");

        assertDeposito(gestor.ubicar(PATENTE, HOY));
    }
}
