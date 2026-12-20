package com.logistica.servicio_logistica.entrega.controllers;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Objects;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.logistica.servicio_logistica.entrega.dto.EntregaRecibidaDto;
import com.logistica.servicio_logistica.entrega.dto.FotosEntregaDto;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;

class EntregasControllerTest {

    private final GestorEntregas gestor = mock(GestorEntregas.class);
    private final GestorRuta gestorRuta = mock(GestorRuta.class);
    private final EntregasController controller = new EntregasController(gestor, gestorRuta);

    private Entrega entregaEnTraslado() {
        Entrega entrega = new Entrega(List.of(), null, 1);
        entrega.iniciarTraslado("AA000AA");
        return entrega;
    }

    @Test
    void recibida_sinBody_confirmaYResponde200() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        var respuesta = controller.confirmarEntrega("e1", null);

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(Estado.ENTREGADA, entrega.getEstadoActual());
        assertTrue(entrega.getFotos().isEmpty());
        verify(gestor).guardarEntrega(entrega);
    }

    @Test
    void recibida_conFoto_laAgregaALista() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        controller.confirmarEntrega("e1", new EntregaRecibidaDto("a.jpg"));

        assertEquals(List.of("a.jpg"), entrega.getFotos());
    }

    @Test
    void recibida_entregaInexistente_responde404() {
        when(gestor.buscarEntregaPorId("e1")).thenReturn(null);

        var respuesta = controller.confirmarEntrega("e1", null);

        assertEquals(HttpStatus.NOT_FOUND, respuesta.getStatusCode());
        verify(gestor, never()).guardarEntrega(any());
    }

    @Test
    void recibida_entregaNoEnTraslado_responde409_yNoGuarda() {
        Entrega entrega = new Entrega(List.of(), null, 1); // PENDIENTE
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        var respuesta = controller.confirmarEntrega("e1", null);

        assertEquals(HttpStatus.CONFLICT, respuesta.getStatusCode());
        assertEquals(Estado.PENDIENTE, entrega.getEstadoActual());
        verify(gestor, never()).guardarEntrega(any());
    }

    private Entrega entregaEntregada() {
        Entrega entrega = entregaEnTraslado();
        entrega.confirmarRecepcion();
        return entrega;
    }

    @Test
    void fotos_agregaVariasAlaEntregaEntregada() {
        Entrega entrega = entregaEntregada();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        var respuesta = controller.cargarFotos("e1", new FotosEntregaDto(List.of("a.jpg", "b.jpg")));

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(List.of("a.jpg", "b.jpg"), entrega.getFotos());
        verify(gestor).guardarEntrega(entrega);
    }

    @Test
    void fotos_dosLlamadas_acumulan() {
        Entrega entrega = entregaEntregada();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        controller.cargarFotos("e1", new FotosEntregaDto(List.of("a.jpg")));
        controller.cargarFotos("e1", new FotosEntregaDto(List.of("b.jpg")));

        assertEquals(List.of("a.jpg", "b.jpg"), entrega.getFotos());
    }

    @Test
    void fotos_listaVaciaONula_responde400() {
        Entrega entrega = entregaEntregada();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        assertEquals(HttpStatus.BAD_REQUEST, controller.cargarFotos("e1", new FotosEntregaDto(List.of())).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.cargarFotos("e1", new FotosEntregaDto(null)).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.cargarFotos("e1", null).getStatusCode());
        verify(gestor, never()).guardarEntrega(any());
    }

    @Test
    void fotos_entregaNoEntregada_responde409() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        var respuesta = controller.cargarFotos("e1", new FotosEntregaDto(List.of("a.jpg")));

        assertEquals(HttpStatus.CONFLICT, respuesta.getStatusCode());
        assertTrue(entrega.getFotos().isEmpty());
        verify(gestor, never()).guardarEntrega(any());
    }

    @Test
    void fotos_entregaInexistente_responde404() {
        when(gestor.buscarEntregaPorId("e1")).thenReturn(null);

        var respuesta = controller.cargarFotos("e1", new FotosEntregaDto(List.of("a.jpg")));

        assertEquals(HttpStatus.NOT_FOUND, respuesta.getStatusCode());
    }

    @Test
    void noRecibida_dejaEstadoNoRecibida_yNoVuelveAPendiente() {
        Entrega entrega = entregaEnTraslado();
        entrega.setEnrutada(true);
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        var respuesta = controller.noConfirmarEntrega("e1");

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(Estado.NO_RECIBIDA, entrega.getEstadoActual());
        assertTrue(entrega.isEnrutada());
        verify(gestor).guardarEntrega(entrega);
    }

    @Test
    void noRecibida_entregaNoEstaParaEntregar() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        controller.noConfirmarEntrega("e1");

        assertFalse(entrega.estaParaEntregar());
    }

    /** Ruta de hoy con las paradas e0, e1, e2; el chofer pidió {@code pedidas} paradas con «siguiente». */
    private static Ruta ruta(int pedidas) {
        Ruta ruta = new Ruta("AA000AA", java.time.LocalDate.now(), List.of("e0", "e1", "e2"));
        ruta.setProximaEntrega(pedidas);
        return ruta;
    }

    @Test
    void noRecibida_elCamionTodaviaNoLlegoALaParada_responde409_yNoGuarda() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);
        when(gestorRuta.rutaDeLaEntrega("e1")).thenReturn(ruta(1)); // va hacia e0: todavía no llegó a e1

        var respuesta = controller.noConfirmarEntrega("e1");

        assertEquals(HttpStatus.CONFLICT, respuesta.getStatusCode());
        assertTrue(respuesta.getBody().contains("todavía no llegó"));
        assertEquals(Estado.EN_TRASLADO, entrega.getEstadoActual());
        verify(gestor, never()).guardarEntrega(any());
    }

    @Test
    void noRecibida_elCamionYaSiguioALaProxima_responde200() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);
        when(gestorRuta.rutaDeLaEntrega("e1")).thenReturn(ruta(3)); // ya va hacia e2

        assertEquals(HttpStatus.OK, controller.noConfirmarEntrega("e1").getStatusCode());
        assertEquals(Estado.NO_RECIBIDA, entrega.getEstadoActual());
    }

    @Test
    void noRecibida_ultimaParadaConElRecorridoTerminado_responde200() {
        Entrega entrega = entregaEnTraslado();
        when(gestor.buscarEntregaPorId("e2")).thenReturn(entrega);
        Ruta ruta = ruta(3);
        ruta.setFechaFin(java.time.LocalDateTime.now());
        when(gestorRuta.rutaDeLaEntrega("e2")).thenReturn(ruta);

        assertEquals(HttpStatus.OK, controller.noConfirmarEntrega("e2").getStatusCode());
    }

    @Test
    void noRecibida_entregaNoEnTraslado_responde409_yNoGuarda() {
        Entrega entrega = new Entrega(List.of(), null, 1); // PENDIENTE
        when(gestor.buscarEntregaPorId("e1")).thenReturn(entrega);

        var respuesta = controller.noConfirmarEntrega("e1");

        assertEquals(HttpStatus.CONFLICT, respuesta.getStatusCode());
        assertEquals(Estado.PENDIENTE, entrega.getEstadoActual());
        verify(gestor, never()).guardarEntrega(any());
    }

    @Test
    void listar_filtraPorEstado() {
        Entrega noRecibida = entregaEnTraslado();
        noRecibida.marcarComoNoRecibida();
        when(gestor.buscarPorEstadoActual(Estado.NO_RECIBIDA)).thenReturn(List.of(noRecibida));

        var respuesta = controller.listarEntregas("NO_RECIBIDA");
        var body = Objects.requireNonNull(respuesta.getBody());

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(1, body.size());
        assertEquals(Estado.NO_RECIBIDA, body.get(0).estadoActual());
    }

    @Test
    void listar_estadoInvalido_responde400() {
        var respuesta = controller.listarEntregas("INVENTADO");

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
    }

    @Test
    void listar_sinEstado_devuelveTodas() {
        when(gestor.getEntregas()).thenReturn(List.of(entregaEnTraslado(), new Entrega(List.of(), null, 1)));

        var respuesta = controller.listarEntregas(null);
        var body = Objects.requireNonNull(respuesta.getBody());

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(2, body.size());
    }

    @Test
    void lote_devuelveUnoPorDonacionConEntrega_yOmiteLasQueNoTienen() {
        UUID conEntrega1 = UUID.randomUUID();
        UUID conEntrega2 = UUID.randomUUID();
        UUID sinEntrega = UUID.randomUUID();
        when(gestor.buscarEntregaDeDonacion(conEntrega1)).thenReturn(entregaEnTraslado());
        when(gestor.buscarEntregaDeDonacion(conEntrega2)).thenReturn(new Entrega(List.of(), null, 1));
        when(gestor.buscarEntregaDeDonacion(sinEntrega)).thenReturn(null);

        var respuesta = controller.obtenerSeguimientos(List.of(
            conEntrega1.toString(), sinEntrega.toString(), conEntrega2.toString()));
        var body = Objects.requireNonNull(respuesta.getBody());

        assertEquals(HttpStatus.OK, respuesta.getStatusCode());
        assertEquals(2, body.size());
        assertEquals(conEntrega1, body.get(0).idDonacion());
        assertEquals(Estado.EN_TRASLADO, body.get(0).estado());
        assertEquals(conEntrega2, body.get(1).idDonacion());
    }

    @Test
    void lote_idsRepetidos_sinDuplicados() {
        UUID id = UUID.randomUUID();
        when(gestor.buscarEntregaDeDonacion(id)).thenReturn(entregaEnTraslado());

        var respuesta = controller.obtenerSeguimientos(List.of(id.toString(), id.toString()));
        var body = Objects.requireNonNull(respuesta.getBody());

        assertEquals(1, body.size());
    }

    @Test
    void lote_uuidInvalido_responde400() {
        var respuesta = controller.obtenerSeguimientos(List.of(UUID.randomUUID().toString(), "no-es-uuid"));

        assertEquals(HttpStatus.BAD_REQUEST, respuesta.getStatusCode());
    }

    @Test
    void lote_vacio_responde400() {
        assertEquals(HttpStatus.BAD_REQUEST, controller.obtenerSeguimientos(List.of()).getStatusCode());
        assertEquals(HttpStatus.BAD_REQUEST, controller.obtenerSeguimientos(null).getStatusCode());
    }
}
