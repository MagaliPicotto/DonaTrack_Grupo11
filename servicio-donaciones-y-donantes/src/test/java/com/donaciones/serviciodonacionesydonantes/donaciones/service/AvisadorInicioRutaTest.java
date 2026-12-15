package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

/** Al iniciar la ruta se avisa una vez a cada entidad y a cada donante, con el link al mapa de seguimiento. */
class AvisadorInicioRutaTest {

    private static final UUID D1 = UUID.fromString("7415e549-0000-4000-8000-000000000001");
    private static final UUID D2 = UUID.fromString("56e038e3-0000-4000-8000-000000000002");

    private NotificacionClient notificaciones;
    private AsignacionRepository asignaciones;
    private AvisadorInicioRuta avisador;
    private EntidadBeneficiaria entidad;
    private Donante ana;
    private Donante juan;

    @BeforeEach
    void preparar() {
        notificaciones = mock(NotificacionClient.class);
        asignaciones = mock(AsignacionRepository.class);
        avisador = new AvisadorInicioRuta(notificaciones, asignaciones, "https://donatrack.test/");
        entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getId()).thenReturn(UUID.randomUUID());
        ana = donante();
        juan = donante();
    }

    private static Donante donante() {
        Donante d = mock(Donante.class);
        when(d.getId()).thenReturn(UUID.randomUUID());
        return d;
    }

    private Asignacion asignacion(UUID id, Donante donante) {
        Donacion original = mock(Donacion.class);
        when(original.getDonante()).thenReturn(donante);
        DonacionIndependiente independiente = mock(DonacionIndependiente.class);
        when(independiente.getId()).thenReturn(id);
        when(independiente.getDonacion()).thenReturn(original);
        Asignacion a = mock(Asignacion.class);
        when(a.getDonacion()).thenReturn(independiente);
        when(a.getEntidad()).thenReturn(entidad);
        return a;
    }

    @Test
    void unaEntidadConDosDonaciones_unSoloAvisoConLasDosYElMapaGeneral() {
        List<UUID> ids = List.of(D1, D2);
        List<Asignacion> enLaRuta = List.of(asignacion(D1, ana), asignacion(D2, juan));
        when(asignaciones.buscarPorDonaciones(ids)).thenReturn(enLaRuta);

        avisador.alIniciarRuta(ids, "AF456DE");

        verify(entidad, times(1)).notificar(notificaciones, "Hay donaciones en camino hacia tu entidad "
                + "(D-7415E549, D-56E038E3) en el camión AF456DE. Seguí la entrega en el mapa: "
                + "https://donatrack.test/entidad/seguimiento");
        verify(ana).notificar(notificaciones, "Tu donación salió hacia la entidad (D-7415E549) en el camión AF456DE. "
                + "Seguí la entrega en el mapa: https://donatrack.test/donante/seguimiento/D-7415E549");
        verify(juan).notificar(eq(notificaciones), anyString());
    }

    @Test
    void sinDonacionesQueCambiaron_noAvisaANadie() {
        avisador.alIniciarRuta(List.of(), "AF456DE");
        verifyNoInteractions(asignaciones, notificaciones);
    }

    @Test
    void siFallaElAvisoALaEntidad_igualAvisaAlDonante() {
        List<UUID> ids = List.of(D1);
        List<Asignacion> enLaRuta = List.of(asignacion(D1, ana));
        when(asignaciones.buscarPorDonaciones(ids)).thenReturn(enLaRuta);
        when(entidad.notificar(eq(notificaciones), anyString())).thenThrow(new RuntimeException("sin conexión"));

        avisador.alIniciarRuta(ids, "AF456DE");

        verify(ana).notificar(eq(notificaciones), anyString());
        verify(juan, never()).notificar(eq(notificaciones), anyString());
    }
}
