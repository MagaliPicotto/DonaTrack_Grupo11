package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;
import com.donaciones.serviciodonacionesydonantes.plugins.BrokerLogisticaClient;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;

class AsignacionesPosiblesTest {
    private static final Subcategoria LECHE = new Subcategoria("Leche", UnidadMedida.LITRO);
    private static final Subcategoria PAN = new Subcategoria("Pan", UnidadMedida.UNIDAD);

    // Mock que responde cuánto tiene cubierto cada necesidad (las necesidades lo usan para calcularlo).
    private final GestorAsignacion cobertura = mock(GestorAsignacion.class);
    private final GestorEntidadesBeneficiarias gestorEntidades = mock(GestorEntidadesBeneficiarias.class);
    private final GestorAsignacion gestorAsignacion = new GestorAsignacion(
        gestorEntidades, mock(com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones.class),
        mock(NotificacionClient.class), mock(BrokerLogisticaClient.class));
    private final DonacionIndependiente donacion = mock(DonacionIndependiente.class);

    @BeforeEach
    void prepararDonacion() {
        when(donacion.getSubcategoria()).thenReturn(LECHE);
        when(donacion.cantidadTotal()).thenReturn(10f);
    }

    private NecesidadExtraordinaria necesidad(long id, Subcategoria subcategoria, float solicitada, float cubierta) {
        NecesidadExtraordinaria necesidad = new NecesidadExtraordinaria(
            new UUID(0, id), subcategoria, "desc", solicitada, "s", cobertura);
        when(cobertura.cantidadAsignada(same(necesidad), any(), any())).thenReturn(cubierta);
        return necesidad;
    }

    private EntidadBeneficiaria entidadCon(Necesidad... necesidades) {
        EntidadBeneficiaria entidad = mock(EntidadBeneficiaria.class);
        when(entidad.getNecesidades()).thenReturn(List.of(necesidades));
        return entidad;
    }

    private void hayEntidades(EntidadBeneficiaria... entidades) {
        when(gestorEntidades.getEntidadesBeneficiarias()).thenReturn(List.of(entidades));
    }

    private static UUID id(long valor) {
        return new UUID(0, valor);
    }

    private List<UUID> ids(List<OpcionEntidad> opciones) {
        return opciones.stream().map(opcion -> opcion.getNecesidad().getId()).toList();
    }

    // --- Qué necesidades se ofrecen

    @Test
    void ofreceSoloLasNecesidadesPendientesSiHayAlguna() {
        NecesidadExtraordinaria pendiente = necesidad(1, LECHE, 50f, 0f);
        NecesidadExtraordinaria satisfecha = necesidad(2, LECHE, 20f, 20f);
        hayEntidades(entidadCon(pendiente), entidadCon(satisfecha));

        AsignacionesPosibles posibles = new AsignacionesPosibles(donacion, gestorAsignacion);

        assertEquals(List.of(id(1)), ids(posibles.getOpcionesEntidades()));
    }

    @Test
    void sinNecesidadesPendientesOfreceLasSatisfechas() {
        NecesidadExtraordinaria satisfecha = necesidad(1, LECHE, 20f, 25f);
        hayEntidades(entidadCon(satisfecha));

        AsignacionesPosibles posibles = new AsignacionesPosibles(donacion, gestorAsignacion);

        assertEquals(List.of(id(1)), ids(posibles.getOpcionesEntidades()));
    }

    @Test
    void nuncaOfreceNecesidadesDesactivadas() {
        NecesidadExtraordinaria desactivada = necesidad(1, LECHE, 50f, 0f);
        desactivada.desactivar();
        hayEntidades(entidadCon(desactivada));

        AsignacionesPosibles posibles = new AsignacionesPosibles(donacion, gestorAsignacion);

        assertTrue(posibles.getOpcionesEntidades().isEmpty());
    }

    @Test
    void soloOfreceNecesidadesDeLaMismaSubcategoria() {
        hayEntidades(entidadCon(necesidad(1, PAN, 50f, 0f)));

        AsignacionesPosibles posibles = new AsignacionesPosibles(donacion, gestorAsignacion);

        assertTrue(posibles.getOpcionesEntidades().isEmpty());
    }

    @Test
    void unaEntidadConDosNecesidadesCompatiblesApareceUnaVezPorNecesidad() {
        hayEntidades(entidadCon(necesidad(1, LECHE, 50f, 0f), necesidad(2, LECHE, 30f, 0f)));

        AsignacionesPosibles posibles = new AsignacionesPosibles(donacion, gestorAsignacion);

        assertEquals(List.of(id(1), id(2)), ids(posibles.getOpcionesEntidades()));
    }

    @Test
    void unaRecurrenteConInicioFuturoNoSeOfreceYUnaVigenteSi() {
        NecesidadRecurrente futura = new NecesidadRecurrente(
            id(1), LECHE, "desc", TipoPeriodo.MENSUAL, LocalDate.now().plusDays(10), 50f, cobertura);
        NecesidadRecurrente vigente = new NecesidadRecurrente(
            id(2), LECHE, "desc", TipoPeriodo.MENSUAL, LocalDate.now(), 50f, cobertura);
        hayEntidades(entidadCon(futura), entidadCon(vigente));

        AsignacionesPosibles posibles = new AsignacionesPosibles(donacion, gestorAsignacion);

        assertEquals(List.of(id(2)), ids(posibles.getOpcionesEntidades()));
    }

    // --- Ranking por compatibilidad

    @Test
    void compatibilidad_ordenaPorLoQueFaltaYNoPorLoSolicitado() {
        NecesidadExtraordinaria casiCubierta = necesidad(1, LECHE, 100f, 95f); // falta 5  -> 10 - 5  =  5
        NecesidadExtraordinaria sinCubrir = necesidad(2, LECHE, 20f, 0f);      // falta 20 -> 10 - 20 = -10

        List<OpcionEntidad> ranking = new CompatibilidadSemantica().armarRanking(
            donacion, List.of(entidadCon(casiCubierta), entidadCon(sinCubrir)), false);

        assertEquals(List.of(id(2), id(1)), ids(ranking));
    }

    // --- Asignar

    @Test
    void asignar_conUnaNecesidadQueNoEsOpcionEsInvalido() {
        hayEntidades(entidadCon(necesidad(1, LECHE, 50f, 0f)));
        AsignacionesPosibles posibles = new AsignacionesPosibles(donacion, gestorAsignacion);

        assertThrows(SolicitudInvalidaException.class, () -> posibles.asignar(id(99)));
    }

    @Test
    void asignar_siLaNecesidadSeDesactivoDespuesDeGenerarLasOpcionesEsConflicto() {
        NecesidadExtraordinaria necesidad = necesidad(1, LECHE, 50f, 0f);
        hayEntidades(entidadCon(necesidad));
        AsignacionesPosibles posibles = new AsignacionesPosibles(donacion, gestorAsignacion);

        necesidad.desactivar();

        assertThrows(ConflictoException.class, () -> posibles.asignar(necesidad.getId()));
    }
}
