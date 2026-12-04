package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnTraslado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.ServicioExternoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.foto.FotoService;
import com.donaciones.serviciodonacionesydonantes.foto.TipoFoto;
import com.donaciones.serviciodonacionesydonantes.plugins.broker.BrokerLogisticaClient;
import com.donaciones.serviciodonacionesydonantes.plugins.broker.dto.EntregaDeDonacionDTO;

class GestorRecepcionTest {

    private final UUID idDonacion = UUID.randomUUID();
    private final UUID otraDonacionDeLaEntrega = UUID.randomUUID();
    private final MockMultipartFile foto = new MockMultipartFile("archivo", "foto.jpg", "image/jpeg", new byte[] {1, 2, 3});
    private final EntregaDeDonacionDTO entrega = new EntregaDeDonacionDTO(
        "entrega-1", "EN_TRASLADO", null, List.of(idDonacion, otraDonacionDeLaEntrega), List.of(), "AB123CD");

    private GestorDonaciones gestorDonaciones;
    private BrokerLogisticaClient broker;
    private FotoService fotoService;
    private AvisadorAdministradores avisadorAdministradores;
    private GestorRecepcion gestor;
    private DonacionIndependiente donacion;

    @BeforeEach
    void preparar() {
        gestorDonaciones = mock(GestorDonaciones.class);
        broker = mock(BrokerLogisticaClient.class);
        fotoService = mock(FotoService.class);
        avisadorAdministradores = mock(AvisadorAdministradores.class);
        gestor = new GestorRecepcion(gestorDonaciones, broker, fotoService, avisadorAdministradores);
        donacion = mock(DonacionIndependiente.class);
        when(gestorDonaciones.buscarDonacionIndependiente(idDonacion)).thenReturn(donacion);
        when(donacion.estadoActual()).thenReturn(mock(EnTraslado.class));
        when(broker.buscarEntregaPorDonacion(idDonacion, "EN_TRASLADO")).thenReturn(Optional.of(entrega));
        when(fotoService.guardar(TipoFoto.RECEPCION, foto)).thenReturn("foto-guardada.jpg");
    }

    @Test
    void confirmar_marcaLaEntregaYTodasSusDonacionesConLaFoto() {
        List<UUID> confirmadas = gestor.confirmar(idDonacion, foto);

        assertEquals(entrega.idsDonaciones(), confirmadas);
        verify(broker).confirmarRecepcion("entrega-1", "foto-guardada.jpg");
        verify(gestorDonaciones).confirmarEntrega(entrega.idsDonaciones(), "AB123CD");
        verify(gestorDonaciones).registrarFotoRecepcion(idDonacion, "foto-guardada.jpg");
        verify(gestorDonaciones).registrarFotoRecepcion(otraDonacionDeLaEntrega, "foto-guardada.jpg");
    }

    @Test
    void confirmar_sinFoto_esInvalido() {
        assertThrows(SolicitudInvalidaException.class, () -> gestor.confirmar(idDonacion, null));
        verify(broker, never()).confirmarRecepcion(any(), any());
    }

    @Test
    void confirmar_donacionQueNoEstaEnTraslado_conflictoSinGuardarFoto() {
        when(donacion.estadoActual()).thenReturn(mock(EnDeposito.class));

        assertThrows(ConflictoException.class, () -> gestor.confirmar(idDonacion, foto));
        verify(fotoService, never()).guardar(any(), any());
    }

    @Test
    void confirmar_siLogisticaFalla_borraLaFotoYNoCambiaEstados() {
        doThrow(new ServicioExternoException("caído", null)).when(broker).confirmarRecepcion(any(), any());

        assertThrows(ServicioExternoException.class, () -> gestor.confirmar(idDonacion, foto));
        verify(fotoService).borrar(TipoFoto.RECEPCION, "foto-guardada.jpg");
        verify(gestorDonaciones, never()).confirmarEntrega(any(), any());
    }

    @Test
    void confirmar_sinEntregaEnLogistica_conflicto() {
        when(broker.buscarEntregaPorDonacion(idDonacion, "EN_TRASLADO")).thenReturn(Optional.empty());

        assertThrows(ConflictoException.class, () -> gestor.confirmar(idDonacion, foto));
    }

    @Test
    void noRecibida_marcaEnLogisticaYPasaAEntregaFallida() {
        List<UUID> afectadas = gestor.informarNoRecibida(idDonacion, " Nadie respondió ");

        assertEquals(entrega.idsDonaciones(), afectadas);
        verify(broker).marcarNoRecibida("entrega-1");
        verify(gestorDonaciones).marcarEntregaFallida(entrega.idsDonaciones(), "Nadie respondió");
        verify(avisadorAdministradores).alFallarEntrega(entrega.idsDonaciones(), "Nadie respondió");
    }

    @Test
    void devolverAlDeposito_entregaNoRecibida_vuelveAPendienteYAsignado() {
        when(donacion.estadoActual()).thenReturn(mock(EntregaFallida.class));
        when(broker.buscarEntregaPorDonacion(idDonacion, "NO_RECIBIDA")).thenReturn(Optional.of(entregaNoRecibida()));
        when(gestorDonaciones.devolverAlDeposito(entrega.idsDonaciones())).thenReturn(entrega.idsDonaciones());

        List<UUID> devueltas = gestor.devolverAlDeposito(idDonacion);

        assertEquals(entrega.idsDonaciones(), devueltas);
        verify(broker).marcarPendiente("entrega-1");
        verify(gestorDonaciones).devolverAlDeposito(entrega.idsDonaciones());
    }

    @Test
    void devolverAlDeposito_donacionSinEntregaFallida_conflicto() {
        assertThrows(ConflictoException.class, () -> gestor.devolverAlDeposito(idDonacion));
        verify(broker, never()).marcarPendiente(any());
    }

    @Test
    void devolverAlDeposito_entregaQueSiguioEnTraslado_laMarcaNoRecibidaYLaVuelveAPendiente() {
        // Entrega fallida que se registró sin avisarle a logística (el camino viejo del admin).
        when(donacion.estadoActual()).thenReturn(mock(EntregaFallida.class));
        when(gestorDonaciones.devolverAlDeposito(entrega.idsDonaciones())).thenReturn(entrega.idsDonaciones());

        List<UUID> devueltas = gestor.devolverAlDeposito(idDonacion);

        assertEquals(entrega.idsDonaciones(), devueltas);
        var orden = org.mockito.Mockito.inOrder(broker);
        orden.verify(broker).marcarNoRecibida("entrega-1");
        orden.verify(broker).marcarPendiente("entrega-1");
    }

    @Test
    void devolverAlDeposito_sinEntregaEnLogistica_conflicto() {
        when(donacion.estadoActual()).thenReturn(mock(EntregaFallida.class));
        when(broker.buscarEntregaPorDonacion(idDonacion, "EN_TRASLADO")).thenReturn(Optional.empty());

        assertThrows(ConflictoException.class, () -> gestor.devolverAlDeposito(idDonacion));
        verify(broker, never()).marcarPendiente(any());
    }

    private EntregaDeDonacionDTO entregaNoRecibida() {
        return new EntregaDeDonacionDTO(entrega.idEntrega(), "NO_RECIBIDA", null, entrega.idsDonaciones(), List.of(),
            entrega.patenteCamion());
    }

    @Test
    void noRecibida_sinJustificacion_esInvalido() {
        assertThrows(SolicitudInvalidaException.class, () -> gestor.informarNoRecibida(idDonacion, " "));
        verify(broker, never()).marcarNoRecibida(any());
    }
}
