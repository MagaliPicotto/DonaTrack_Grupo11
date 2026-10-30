package com.donaciones.serviciodonacionesydonantes.asignacion.jobs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.controllers.AsignacionController;
import com.donaciones.serviciodonacionesydonantes.asignacion.dto.AsignarDTO;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.CompatibilidadSemantica;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionPosibleRepositoryEnMemoria;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepositoryEnMemoria;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.AvisadorAsignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;

class GeneradorAsignacionesPosiblesTest {
    private static final Subcategoria LECHE = new Subcategoria("Leche", UnidadMedida.LITRO);
    private static final Subcategoria PAN = new Subcategoria("Pan", UnidadMedida.UNIDAD);
    private static final UUID ID_DONACION = new UUID(0, 7);

    // Mock que responde cuánto tiene cubierto cada necesidad (las necesidades lo usan para calcularlo).
    private final GestorAsignacion cobertura = mock(GestorAsignacion.class);
    private final GestorEntidadesBeneficiarias gestorEntidades = mock(GestorEntidadesBeneficiarias.class);
    private final GestorDonaciones gestorDonaciones = mock(GestorDonaciones.class);
    private final GestorAsignacion gestorAsignacion = new GestorAsignacion(
            new AsignacionPosibleRepositoryEnMemoria(), new AsignacionRepositoryEnMemoria());
    private final GeneradorAsignacionesPosibles generador = new GeneradorAsignacionesPosibles(
            gestorDonaciones, gestorAsignacion, gestorEntidades);
    private final DonacionIndependiente donacion = mock(DonacionIndependiente.class);

    @BeforeEach
    void prepararDonacion() {
        when(donacion.getId()).thenReturn(ID_DONACION);
        when(donacion.getSubcategoria()).thenReturn(LECHE);
        when(donacion.cantidadTotal()).thenReturn(10f);
        when(donacion.estadoActual()).thenReturn(new EnDeposito(LocalDateTime.now()));
        when(gestorDonaciones.obtenerTodasLasDonacionesIndependientes()).thenReturn(List.of(donacion));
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

    private List<UUID> ids(List<AsignacionPosible> opciones) {
        return opciones.stream().map(opcion -> opcion.getNecesidad().getId()).toList();
    }

    private List<AsignacionPosible> generadas() {
        return generador.generarAsignacionesPosibles().get(0).opciones();
    }

    @Test
    void ofreceSoloLasNecesidadesPendientesSiHayAlguna() {
        NecesidadExtraordinaria pendiente = necesidad(1, LECHE, 50f, 0f);
        NecesidadExtraordinaria satisfecha = necesidad(2, LECHE, 20f, 20f);
        hayEntidades(entidadCon(pendiente), entidadCon(satisfecha));

        assertEquals(List.of(id(1)), ids(generadas()));
    }

    @Test
    void sinNecesidadesPendientesOfreceLasSatisfechas() {
        NecesidadExtraordinaria satisfecha = necesidad(1, LECHE, 20f, 25f);
        hayEntidades(entidadCon(satisfecha));

        assertEquals(List.of(id(1)), ids(generadas()));
    }

    @Test
    void nuncaOfreceNecesidadesDesactivadas() {
        NecesidadExtraordinaria desactivada = necesidad(1, LECHE, 50f, 0f);
        desactivada.desactivar();
        hayEntidades(entidadCon(desactivada));

        assertTrue(generadas().isEmpty());
    }

    @Test
    void soloOfreceNecesidadesDeLaMismaSubcategoria() {
        hayEntidades(entidadCon(necesidad(1, PAN, 50f, 0f)));

        assertTrue(generadas().isEmpty());
    }

    @Test
    void unaEntidadConDosNecesidadesCompatiblesApareceUnaVezPorNecesidad() {
        hayEntidades(entidadCon(necesidad(1, LECHE, 50f, 0f), necesidad(2, LECHE, 30f, 0f)));

        assertEquals(List.of(id(1), id(2)), ids(generadas()));
    }

    @Test
    void unaRecurrenteConInicioFuturoNoSeOfreceYUnaVigenteSi() {
        NecesidadRecurrente futura = new NecesidadRecurrente(
            id(1), LECHE, "desc", TipoPeriodo.MENSUAL, LocalDate.now().plusDays(10), 50f, cobertura);
        NecesidadRecurrente vigente = new NecesidadRecurrente(
            id(2), LECHE, "desc", TipoPeriodo.MENSUAL, LocalDate.now(), 50f, cobertura);
        hayEntidades(entidadCon(futura), entidadCon(vigente));

        assertEquals(List.of(id(2)), ids(generadas()));
    }

    @Test
    void compatibilidad_ordenaPorLoQueFaltaYNoPorLoSolicitado() {
        NecesidadExtraordinaria casiCubierta = necesidad(1, LECHE, 100f, 95f);
        NecesidadExtraordinaria sinCubrir = necesidad(2, LECHE, 20f, 0f);

        List<AsignacionPosible> ranking = new CompatibilidadSemantica().armarRanking(
            donacion, List.of(entidadCon(casiCubierta), entidadCon(sinCubrir)), false);

        assertEquals(List.of(id(2), id(1)), ids(ranking));
    }

    @Test
    void siYaHayFilasNoVuelveAGenerar() {
        hayEntidades(entidadCon(necesidad(1, LECHE, 50f, 0f)));

        assertEquals(1, generadas().size());
        assertTrue(generador.generarAsignacionesPosibles().isEmpty());
        assertEquals(1, gestorAsignacion.listarPosibles(ID_DONACION).size());
    }

    @Test
    void asignar_conUnaNecesidadQueNoEsOpcionEsInvalido() {
        hayEntidades(entidadCon(necesidad(1, LECHE, 50f, 0f)));
        generadas();
        AsignacionController controller = new AsignacionController(
                gestorAsignacion, mock(GestorDonaciones.class), mock(AvisadorAsignacion.class), generador);

        assertThrows(SolicitudInvalidaException.class,
                () -> controller.asignarDonacion(new AsignarDTO(ID_DONACION, id(99))));
    }

    @Test
    void asignar_siLaNecesidadSeDesactivoDespuesDeGenerarLasOpcionesEsConflicto() {
        NecesidadExtraordinaria necesidad = necesidad(1, LECHE, 50f, 0f);
        hayEntidades(entidadCon(necesidad));
        AsignacionPosible posible = generadas().get(0);

        necesidad.desactivar();

        assertThrows(ConflictoException.class, posible::asignar);
    }
}
