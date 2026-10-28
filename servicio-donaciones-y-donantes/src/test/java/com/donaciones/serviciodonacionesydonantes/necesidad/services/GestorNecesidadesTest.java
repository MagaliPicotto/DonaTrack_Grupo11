package com.donaciones.serviciodonacionesydonantes.necesidad.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.categoria.services.GestorCategoria;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.service.GestorEntidadesBeneficiarias;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.ModificarNecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadExtraordinariaDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.NecesidadRecurrenteDto;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadRecurrente;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;

class GestorNecesidadesTest {
    private static final Subcategoria LECHE = new Subcategoria("Leche", UnidadMedida.LITRO);
    private static final Subcategoria PAN = new Subcategoria("Pan", UnidadMedida.UNIDAD);

    private final GestorEntidadesBeneficiarias gestorEntidades = mock(GestorEntidadesBeneficiarias.class);
    private final GestorCategoria gestorCategoria = mock(GestorCategoria.class);
    private final GestorAsignacion gestorAsignacion = mock(GestorAsignacion.class);
    private final GestorNecesidades gestor = new GestorNecesidades(gestorEntidades, gestorCategoria, gestorAsignacion);
    private final EntidadBeneficiaria entidad = new EntidadBeneficiaria(mock(PersonaJuridica.class), null);

    @BeforeEach
    void prepararMocks() {
        when(gestorEntidades.obtenerPorId(1)).thenReturn(entidad);
        when(gestorEntidades.obtenerPorId(99)).thenThrow(new NoEncontradoException("No existe la entidad"));
        when(gestorCategoria.buscarSubcategoriaPorNombre("Leche")).thenReturn(LECHE);
        when(gestorCategoria.buscarSubcategoriaPorNombre("Pan")).thenReturn(PAN);
        when(gestorCategoria.buscarSubcategoriaPorNombre("Inexistente"))
            .thenThrow(new IllegalArgumentException("No existe la subcategoria"));
    }

    private NecesidadRecurrenteDto recurrente(LocalDate inicio) {
        return new NecesidadRecurrenteDto("Leche", "Leche para el comedor", 50f, TipoPeriodo.MENSUAL, inicio);
    }

    private NecesidadExtraordinariaDto extraordinaria(String subcategoria, float cantidad) {
        return new NecesidadExtraordinariaDto(subcategoria, "Abrigos por ola de frío", cantidad, "Emergencia");
    }

    // --- Crear

    @Test
    void crearNecesidad_asignaIdsCorrelativosYLaAgregaALaEntidad() {
        Necesidad primera = gestor.crearNecesidad(recurrente(null), 1);
        Necesidad segunda = gestor.crearNecesidad(extraordinaria("Leche", 30f), 1);

        assertEquals(1, primera.getId());
        assertEquals(2, segunda.getId());
        assertEquals(2, entidad.getNecesidades().size());
        assertSame(primera, gestor.obtenerNecesidad(1));
    }

    @Test
    void crearRecurrente_sinInicioArrancaHoy() {
        NecesidadRecurrente necesidad = (NecesidadRecurrente) gestor.crearNecesidad(recurrente(null), 1);

        assertEquals(LocalDate.now(), necesidad.getPeriodoActual().getInicioPeriodo());
    }

    @Test
    void crearRecurrente_conInicioFuturoLoRespeta() {
        LocalDate futuro = LocalDate.now().plusDays(10);

        NecesidadRecurrente necesidad = (NecesidadRecurrente) gestor.crearNecesidad(recurrente(futuro), 1);

        assertEquals(futuro, necesidad.getPeriodoActual().getInicioPeriodo());
    }

    @Test
    void crearRecurrente_conInicioPasadoEsInvalido() {
        LocalDate ayer = LocalDate.now().minusDays(1);

        assertThrows(SolicitudInvalidaException.class, () -> gestor.crearNecesidad(recurrente(ayer), 1));
        assertTrue(entidad.getNecesidades().isEmpty());
    }

    @Test
    void crearNecesidad_conEntidadInexistenteEsNoEncontrado() {
        assertThrows(NoEncontradoException.class, () -> gestor.crearNecesidad(recurrente(null), 99));
    }

    @Test
    void crearNecesidad_conSubcategoriaInexistenteEsInvalidoYNoConsumeId() {
        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.crearNecesidad(extraordinaria("Inexistente", 30f), 1));

        assertEquals(1, gestor.crearNecesidad(extraordinaria("Leche", 30f), 1).getId());
    }

    @Test
    void crearNecesidad_conCantidadFraccionariaParaUnidadEsInvalido() {
        assertThrows(SolicitudInvalidaException.class, () -> gestor.crearNecesidad(extraordinaria("Pan", 2.5f), 1));
        assertTrue(entidad.getNecesidades().isEmpty());
    }

    // --- Eliminar, reactivar y obtener

    @Test
    void eliminarNecesidad_desactivaSinBorrarYSePuedeReactivar() {
        gestor.crearNecesidad(recurrente(null), 1);

        gestor.eliminarNecesidad(1);
        assertFalse(gestor.obtenerNecesidad(1).isActiva());

        gestor.reactivarNecesidad(1);
        assertTrue(gestor.obtenerNecesidad(1).isActiva());
    }

    @Test
    void obtenerEliminarYReactivar_conIdInexistenteEsNoEncontrado() {
        assertThrows(NoEncontradoException.class, () -> gestor.obtenerNecesidad(7));
        assertThrows(NoEncontradoException.class, () -> gestor.eliminarNecesidad(7));
        assertThrows(NoEncontradoException.class, () -> gestor.reactivarNecesidad(7));
    }

    // --- Modificar

    @Test
    void modificarRecurrente_cambiaDescripcionCantidadYTipo() {
        gestor.crearNecesidad(recurrente(null), 1);

        gestor.modificarNecesidad(new ModificarNecesidadRecurrenteDto(1, "Leche entera", 80f, TipoPeriodo.SEMANAL));

        NecesidadRecurrente necesidad = (NecesidadRecurrente) gestor.obtenerNecesidad(1);
        assertEquals("Leche entera", necesidad.getDescripcion());
        assertEquals(80f, necesidad.getCantidadSolicitada());
        assertEquals(TipoPeriodo.SEMANAL, necesidad.getTipoPeriodo());
    }

    @Test
    void modificarRecurrente_sinTipoMantieneElTipoActual() {
        gestor.crearNecesidad(recurrente(null), 1);

        gestor.modificarNecesidad(new ModificarNecesidadRecurrenteDto(1, "Otra descripción", 60f, null));

        assertEquals(TipoPeriodo.MENSUAL, ((NecesidadRecurrente) gestor.obtenerNecesidad(1)).getTipoPeriodo());
    }

    @Test
    void modificarExtraordinaria_cambiaDescripcionYCantidad() {
        gestor.crearNecesidad(extraordinaria("Leche", 30f), 1);

        gestor.modificarNecesidad(new ModificarNecesidadExtraordinariaDto(1, "Más abrigos", 40f));

        NecesidadExtraordinaria necesidad = (NecesidadExtraordinaria) gestor.obtenerNecesidad(1);
        assertEquals("Más abrigos", necesidad.getDescripcion());
        assertEquals(40f, necesidad.getCantidadSolicitada());
        assertEquals("Emergencia", necesidad.getSituacion());
    }

    @Test
    void modificar_conElTipoEquivocadoEsInvalido() {
        gestor.crearNecesidad(recurrente(null), 1);
        gestor.crearNecesidad(extraordinaria("Leche", 30f), 1);

        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.modificarNecesidad(new ModificarNecesidadRecurrenteDto(2, "x", 10f, null)));
        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.modificarNecesidad(new ModificarNecesidadExtraordinariaDto(1, "x", 10f)));
    }

    @Test
    void modificar_conCantidadInvalidaNoDejaNadaAMedioModificar() {
        gestor.crearNecesidad(extraordinaria("Pan", 10f), 1);

        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.modificarNecesidad(new ModificarNecesidadExtraordinariaDto(1, "Descripción nueva", 2.5f)));

        Necesidad necesidad = gestor.obtenerNecesidad(1);
        assertEquals("Abrigos por ola de frío", necesidad.getDescripcion());
        assertEquals(10f, necesidad.getCantidadSolicitada());
    }

    // --- Listados e historial

    @Test
    void listarNecesidades_filtraPorActivaYSatisfecha() {
        gestor.crearNecesidad(recurrente(null), 1);
        gestor.crearNecesidad(extraordinaria("Leche", 30f), 1);
        gestor.eliminarNecesidad(1);

        assertEquals(List.of(2), ids(gestor.listarNecesidades(true, null)));
        assertEquals(List.of(1), ids(gestor.listarNecesidades(false, null)));
        assertEquals(List.of(1, 2), ids(gestor.listarNecesidades(null, false)));
        assertTrue(gestor.listarNecesidades(null, true).isEmpty());
    }

    @Test
    void listarNecesidadesDeEntidad_traeSoloLasDeEsaEntidad() {
        gestor.crearNecesidad(recurrente(null), 1);
        gestor.crearNecesidad(extraordinaria("Leche", 30f), 1);

        assertEquals(List.of(1, 2), ids(gestor.listarNecesidadesDeEntidad(1, null, null)));
        assertThrows(NoEncontradoException.class, () -> gestor.listarNecesidadesDeEntidad(99, null, null));
    }

    @Test
    void obtenerHistorialPeriodos_soloParaRecurrentes() {
        gestor.crearNecesidad(recurrente(null), 1);
        gestor.crearNecesidad(extraordinaria("Leche", 30f), 1);

        assertTrue(gestor.obtenerHistorialPeriodos(1).isEmpty());
        assertThrows(SolicitudInvalidaException.class, () -> gestor.obtenerHistorialPeriodos(2));
    }

    private List<Integer> ids(List<Necesidad> necesidades) {
        return necesidades.stream().map(Necesidad::getId).toList();
    }
}
