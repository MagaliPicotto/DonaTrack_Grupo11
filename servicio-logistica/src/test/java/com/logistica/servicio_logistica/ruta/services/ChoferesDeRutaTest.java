package com.logistica.servicio_logistica.ruta.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.logistica.servicio_logistica.camion.controllers.CamionController;
import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.services.GestorCamiones;
import com.logistica.servicio_logistica.camion.services.GestorUbicacionCamion;
import com.logistica.servicio_logistica.entrega.repository.EntregaRepository;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.controllers.RutaController;
import com.logistica.servicio_logistica.ruta.dto.RutaDelDiaDto;
import com.logistica.servicio_logistica.ruta.jobs.InicializadorParaGenerador;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.repository.RutaRepository;

/** Choferes habilitados en cada camión y quién inició cada ruta. */
class ChoferesDeRutaTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 2);

    private final RutaRepository rutas = mock(RutaRepository.class);
    private final GestorRuta gestorRuta = new GestorRuta(rutas, mock(EntregaRepository.class));

    private Ruta ruta() {
        return new Ruta("AB123CD", HOY, List.of());
    }

    // ------------------------------------------------------------ iniciar

    @Test
    void alIniciarQuedaRegistradoQuienYCuando() {
        Ruta ruta = ruta();

        gestorRuta.iniciar(ruta, "chofer-juan");

        assertEquals("chofer-juan", ruta.getIdChofer());
        assertNotNull(ruta.getFechaInicio());
    }

    @Test
    void otroChoferNoPuedeIniciarUnaRutaQueYaInicioJuan() {
        Ruta ruta = ruta();
        gestorRuta.iniciar(ruta, "chofer-juan");

        assertThrows(IllegalStateException.class, () -> gestorRuta.iniciar(ruta, "chofer-ana"));
        assertEquals("chofer-juan", ruta.getIdChofer());
        assertTrue(ruta.laPuedeSeguir("chofer-juan"));
        assertFalse(ruta.laPuedeSeguir("chofer-ana"));
    }

    @Test
    void volverAIniciarlaElMismoChoferNoCambiaLaHoraDeInicio() {
        Ruta ruta = ruta();
        gestorRuta.iniciar(ruta, "chofer-juan");
        LocalDateTime inicio = ruta.getFechaInicio();

        gestorRuta.iniciar(ruta, "chofer-juan");

        assertEquals(inicio, ruta.getFechaInicio());
    }

    @Test
    void elAdminLaReasignaAOtroChofer() {
        Ruta ruta = ruta();
        gestorRuta.iniciar(ruta, "chofer-juan");
        when(rutas.save(any())).thenAnswer(i -> i.getArgument(0));

        gestorRuta.reasignar(ruta, "chofer-ana");

        assertEquals("chofer-ana", ruta.getIdChofer());
        assertTrue(ruta.laPuedeSeguir("chofer-ana"));
        verify(rutas).save(ruta);
    }

    @Test
    void elControllerRespondeConflictoSiYaLaInicioOtro() {
        Ruta ruta = ruta();
        ruta.setIdChofer("chofer-juan");
        GestorRuta gestor = mock(GestorRuta.class);
        when(gestor.obtenerRuta("AB123CD", HOY)).thenReturn(ruta);
        org.mockito.Mockito.doThrow(new IllegalStateException("La ruta ya la inició otro chofer."))
            .when(gestor).iniciar(ruta, "chofer-ana");
        RutaController controller = new RutaController(gestor, mock(InicializadorParaGenerador.class),
            mock(GestorEntregas.class), mock(ConsultaRutasDelDia.class));

        assertEquals(HttpStatus.CONFLICT, controller.iniciarRuta("AB123CD", HOY, "chofer-ana").getStatusCode());
        assertEquals(HttpStatus.CONFLICT, controller.obtenerSiguienteDireccion("AB123CD", HOY, "chofer-ana").getStatusCode());
    }

    // ------------------------------------------------------------ fin del recorrido

    @Test
    void elRecorridoSeFinalizaRecienDespuesDeLaUltimaParada() {
        Ruta ruta = new Ruta("AB123CD", HOY, List.of("e1", "e2"));
        assertThrows(IllegalStateException.class, () -> ruta.finalizar("chofer-juan"));   // sin iniciar

        ruta.setIdChofer("chofer-juan");
        ruta.setFechaInicio(LocalDateTime.of(2026, 12, 2, 8, 0));
        ruta.obtenerProximaEntregaId();
        assertThrows(IllegalStateException.class, () -> ruta.finalizar("chofer-juan"));   // falta la 2
        ruta.obtenerProximaEntregaId();
        assertThrows(IllegalStateException.class, () -> ruta.finalizar("chofer-ana"));    // la sigue Juan

        ruta.finalizar("chofer-juan");
        assertNotNull(ruta.getFechaFin());
        assertNull(ruta.obtenerProximaEntregaId());
    }

    @Test
    void finalizarGuardaLaRuta() {
        Ruta ruta = ruta();
        ruta.setFechaInicio(LocalDateTime.of(2026, 12, 2, 8, 0));

        gestorRuta.finalizar(ruta, "chofer-juan");

        verify(rutas).save(ruta);
    }

    @Test
    void elControllerDeFinalizarResponde404Y409() {
        Ruta ruta = ruta();
        GestorRuta gestor = mock(GestorRuta.class);
        when(gestor.obtenerRuta("AB123CD", HOY)).thenReturn(ruta);
        org.mockito.Mockito.doThrow(new IllegalStateException("Todavía quedan paradas por recorrer."))
            .when(gestor).finalizar(ruta, "chofer-ana");
        RutaController controller = new RutaController(gestor, mock(InicializadorParaGenerador.class),
            mock(GestorEntregas.class), mock(ConsultaRutasDelDia.class));

        assertEquals(HttpStatus.NOT_FOUND, controller.finalizarRuta("ZZ999ZZ", HOY, "chofer-ana").getStatusCode());
        assertEquals(HttpStatus.CONFLICT, controller.finalizarRuta("AB123CD", HOY, "chofer-ana").getStatusCode());
        assertEquals(HttpStatus.OK, controller.finalizarRuta("AB123CD", HOY, "chofer-juan").getStatusCode());
    }

    // ------------------------------------------------------------ detalle de una ruta

    @Test
    void elDetalleTraeQuienLaInicio() {
        Ruta ruta = ruta();
        ruta.setIdChofer("chofer-juan");
        ruta.setFechaInicio(LocalDateTime.of(2026, 12, 2, 8, 15));
        ruta.setFechaFin(LocalDateTime.of(2026, 12, 2, 13, 40));
        GestorRuta gestor = mock(GestorRuta.class);
        GestorEntregas entregas = mock(GestorEntregas.class);
        when(gestor.obtenerRuta("AB123CD", HOY)).thenReturn(ruta);
        when(entregas.buscarPorIds(any())).thenReturn(List.of());
        ConsultaRutasDelDia consulta = new ConsultaRutasDelDia(gestor, entregas,
            new GestorUbicacionCamion(gestor, entregas, -34.6, -58.4));

        RutaDelDiaDto detalle = consulta.rutaDe("AB123CD", HOY);

        assertEquals("chofer-juan", detalle.idChofer());
        assertEquals(LocalDateTime.of(2026, 12, 2, 8, 15), detalle.fechaInicio());
        assertEquals(LocalDateTime.of(2026, 12, 2, 13, 40), detalle.fechaFin());
        assertEquals(0, detalle.paradaActual());
        assertNull(consulta.rutaDe("ZZ999ZZ", HOY));
    }

    // ------------------------------------------------------------ choferes del camión

    @Test
    void unCamionHabilitaSoloASusChoferes() {
        Camion camion = new Camion("AB123CD", 10f, 2f, 1000f, true);
        camion.setIdsChoferes(List.of("chofer-juan", "chofer-ana"));

        assertTrue(camion.habilita("chofer-juan"));
        assertFalse(camion.habilita("chofer-pedro"));
        assertFalse(camion.habilita(null));
    }

    @Test
    void modificarConListaDeChoferesLaReemplazaYSinElCampoNoLaToca() {
        GestorCamiones gestor = mock(GestorCamiones.class);
        Camion existente = new Camion("AB123CD", 10f, 2f, 1000f, true);
        existente.setIdsChoferes(List.of("chofer-juan"));
        when(gestor.buscarCamion("AB123CD")).thenReturn(existente);
        CamionController controller = new CamionController(gestor, mock(GestorUbicacionCamion.class));

        // Sin "idsChoferes" en el pedido (como lo arma Jackson): la lista queda igual.
        controller.modificarCamion("AB123CD", new Camion("AB123CD", 10f, 2f, 1000f, true));
        assertEquals(List.of("chofer-juan"), existente.getIdsChoferes());

        Camion conChoferes = new Camion("AB123CD", 10f, 2f, 1000f, true);
        conChoferes.setIdsChoferes(List.of("chofer-ana", "chofer-pedro"));
        controller.modificarCamion("AB123CD", conChoferes);
        assertEquals(List.of("chofer-ana", "chofer-pedro"), existente.getIdsChoferes());
    }

    @Test
    void unPedidoJsonSinIdsChoferesNoBorraLaLista() throws Exception {
        com.fasterxml.jackson.databind.ObjectMapper json = new com.fasterxml.jackson.databind.ObjectMapper();

        Camion sinCampo = json.readValue("{\"patente\":\"AB123CD\",\"volumen\":10}", Camion.class);
        Camion conCampo = json.readValue("{\"patente\":\"AB123CD\",\"idsChoferes\":[\"chofer-ana\"]}", Camion.class);

        assertFalse(sinCampo.choferesInformados());
        assertTrue(conCampo.choferesInformados());
        assertEquals(List.of("chofer-ana"), conCampo.getIdsChoferes());
        // Y en las respuestas viaja la lista.
        assertTrue(json.writeValueAsString(conCampo).contains("\"idsChoferes\":[\"chofer-ana\"]"));
    }

    @Test
    void camionesDeUnChofer() {
        com.logistica.servicio_logistica.camion.repository.CamionRepository repo =
            mock(com.logistica.servicio_logistica.camion.repository.CamionRepository.class);
        Camion camion = new Camion("AB123CD", 10f, 2f, 1000f, true);
        when(repo.findByIdsChoferes("chofer-juan")).thenReturn(List.of(camion));
        GestorCamiones gestor = new GestorCamiones(repo);

        assertEquals(List.of(camion), gestor.camionesDeChofer("chofer-juan"));
        assertTrue(gestor.camionesDeChofer(" ").isEmpty());
    }
}
