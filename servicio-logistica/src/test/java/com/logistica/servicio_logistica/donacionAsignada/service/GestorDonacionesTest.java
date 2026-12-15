package com.logistica.servicio_logistica.donacionAsignada.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.logistica.servicio_logistica.conexiones.GeocodeClient;
import com.logistica.servicio_logistica.conexiones.dtos.RespuestaGeocode;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionPendiente;
import com.logistica.servicio_logistica.donacionAsignada.repository.DonacionPendienteRepository;
import com.logistica.servicio_logistica.donacionAsignada.repository.HistorialDonacionesRepository;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;

class GestorDonacionesTest {

    private final DonacionPendienteRepository pendientes = mock(DonacionPendienteRepository.class);
    private final HistorialDonacionesRepository historial = mock(HistorialDonacionesRepository.class);
    private final GestorEntregas gestorEntregas = mock(GestorEntregas.class);
    private final GeocodeClient geocode = mock(GeocodeClient.class);
    private final GestorDonaciones gestor = new GestorDonaciones(gestorEntregas, geocode, historial, pendientes);

    @Test
    @SuppressWarnings("null") // captor.capture() devuelve null: es un matcher de Mockito
    void agregar_geocodificaYGuardaLaPendiente() {
        DonacionAsignada donacion = donacion(1);
        when(geocode.obtenerCoordenadas(any())).thenReturn(new RespuestaGeocode("Calle 1", -34.6, -58.4));

        gestor.agregarDonacion(donacion);

        ArgumentCaptor<DonacionPendiente> captor = ArgumentCaptor.forClass(DonacionPendiente.class);
        verify(pendientes).save(captor.capture());
        assertEquals(-34.6, captor.getValue().getDonacion().getDireccion().getLatitud());
        assertEquals(-58.4, captor.getValue().getDonacion().getDireccion().getLongitud());
    }

    @Test
    @SuppressWarnings("null") // any() devuelve null: es un matcher de Mockito
    void agregar_siElGeocodeFallaYLaCiudadNoSeConoce_noGuarda() {
        when(geocode.obtenerCoordenadas(any())).thenThrow(new RuntimeException("sin mapa"));
        DonacionAsignada lejos = new DonacionAsignada(1f, 1f, 1f,
            new Direccion("Calle", 1, "Ushuaia", "Tierra del Fuego", "Argentina", "", "9410"));

        assertThrows(RuntimeException.class, () -> gestor.agregarDonacion(lejos));
        verify(pendientes, never()).save(any());
    }

    @Test
    @SuppressWarnings("null") // captor.capture() devuelve null: es un matcher de Mockito
    void agregar_siElGeocodeFallaEnElAmba_usaLasCoordenadasAproximadas() {
        when(geocode.obtenerCoordenadas(any())).thenThrow(new RuntimeException("403"));

        gestor.agregarDonacion(donacion(1));

        ArgumentCaptor<DonacionPendiente> captor = ArgumentCaptor.forClass(DonacionPendiente.class);
        verify(pendientes).save(captor.capture());
        Direccion direccion = captor.getValue().getDonacion().getDireccion();
        assertEquals(-34.60, direccion.getLatitud(), 0.01);
        assertEquals(-58.41, direccion.getLongitud(), 0.01);
    }

    @Test
    void cargar_sinPendientes_noCreaEntregas() {
        when(pendientes.findAll()).thenReturn(List.of());

        assertTrue(gestor.cargarDonacionesParaEntregar().isEmpty());
        verify(gestorEntregas, never()).agregarEntrega(anyList(), any());
    }

    @Test
    void cargar_mismaDireccion_unaEntrega() {
        when(pendientes.findAll()).thenReturn(List.of(new DonacionPendiente(donacion(1)), new DonacionPendiente(donacion(1))));
        when(gestorEntregas.agregarEntrega(anyList(), any())).thenReturn(mock(Entrega.class));

        assertEquals(1, gestor.cargarDonacionesParaEntregar().size());

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<DonacionAsignada>> captor = ArgumentCaptor.forClass(List.class);
        verify(gestorEntregas).agregarEntrega(captor.capture(), any());
        assertEquals(2, captor.getValue().size());
    }

    @Test
    void cargar_direccionesDistintas_dosEntregas() {
        when(pendientes.findAll()).thenReturn(List.of(new DonacionPendiente(donacion(1)), new DonacionPendiente(donacion(2))));
        when(gestorEntregas.agregarEntrega(anyList(), any())).thenReturn(mock(Entrega.class));

        assertEquals(2, gestor.cargarDonacionesParaEntregar().size());
        verify(gestorEntregas, times(2)).agregarEntrega(anyList(), any());
    }

    private DonacionAsignada donacion(int numero) {
        return new DonacionAsignada(1f, 1f, 1f,
            new Direccion("Calle", numero, "CABA", "CABA", "Argentina", "", "1000"));
    }
}
