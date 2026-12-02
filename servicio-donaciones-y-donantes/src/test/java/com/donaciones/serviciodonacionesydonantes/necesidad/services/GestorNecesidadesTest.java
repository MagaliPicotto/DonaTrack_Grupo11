package com.donaciones.serviciodonacionesydonantes.necesidad.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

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
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;

class GestorNecesidadesTest {
    private static final UUID ID_ENTIDAD = UUID.fromString("3fa85f64-5717-4562-b3fc-2c963f66afa6");
    private static final UUID ID_INEXISTENTE = UUID.fromString("00000000-0000-0000-0000-000000000063");
    private static final Subcategoria LECHE = new Subcategoria("Leche", UnidadMedida.LITRO);
    private static final Subcategoria PAN = new Subcategoria("Pan", UnidadMedida.UNIDAD);

    private final GestorEntidadesBeneficiarias gestorEntidades = mock(GestorEntidadesBeneficiarias.class);
    private final GestorCategoria gestorCategoria = mock(GestorCategoria.class);
    private final GestorAsignacion gestorAsignacion = mock(GestorAsignacion.class);
    private final NecesidadesEnMemoria necesidades = new NecesidadesEnMemoria();
    private final GestorNecesidades gestor =
        new GestorNecesidades(gestorEntidades, gestorCategoria, gestorAsignacion, necesidades);
    private final EntidadBeneficiaria entidad = new EntidadBeneficiaria(mock(PersonaJuridica.class), null);

    @BeforeEach
    void prepararMocks() {
        entidad.setId(ID_ENTIDAD);
        when(gestorEntidades.obtenerPorId(ID_ENTIDAD)).thenReturn(entidad);
        when(gestorEntidades.obtenerPorId(ID_INEXISTENTE)).thenThrow(new NoEncontradoException("No existe la entidad"));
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

    // --- Listado de entidades

    @Test
    void contarVigentesPorEntidad_unaSolaBusquedaParaTodasYSinVolverABuscarLaEntidad() {
        gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);
        gestor.crearNecesidad(extraordinaria("Leche", 30f), ID_ENTIDAD);
        UUID otra = UUID.randomUUID();
        org.mockito.Mockito.clearInvocations(gestorEntidades);

        java.util.Map<UUID, Long> vigentes = gestor.contarVigentesPorEntidad(List.of(ID_ENTIDAD, otra));

        assertEquals(2L, vigentes.get(ID_ENTIDAD));
        assertFalse(vigentes.containsKey(otra));
        org.mockito.Mockito.verifyNoInteractions(gestorEntidades);
    }

    // --- Crear

    @Test
    void crear_idsDistintosYEnLaEntidad() {
        Necesidad primera = gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);
        Necesidad segunda = gestor.crearNecesidad(extraordinaria("Leche", 30f), ID_ENTIDAD);

        assertNotNull(primera.getId());
        assertNotNull(segunda.getId());
        assertNotEquals(primera.getId(), segunda.getId());
        assertEquals(2, entidad.getNecesidades().size());
        assertSame(primera, gestor.obtenerNecesidad(primera.getId()));
    }

    @Test
    void crearRecurrente_sinInicio_arrancaHoy() {
        NecesidadRecurrente necesidad = (NecesidadRecurrente) gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);

        assertEquals(LocalDate.now(), necesidad.getPeriodoActual().getInicioPeriodo());
    }

    @Test
    void crearRecurrente_inicioFuturo_loRespeta() {
        LocalDate futuro = LocalDate.now().plusDays(10);

        NecesidadRecurrente necesidad = (NecesidadRecurrente) gestor.crearNecesidad(recurrente(futuro), ID_ENTIDAD);

        assertEquals(futuro, necesidad.getPeriodoActual().getInicioPeriodo());
    }

    @Test
    void crearRecurrente_inicioPasado_invalido() {
        LocalDate ayer = LocalDate.now().minusDays(1);

        assertThrows(SolicitudInvalidaException.class, () -> gestor.crearNecesidad(recurrente(ayer), ID_ENTIDAD));
        assertTrue(entidad.getNecesidades().isEmpty());
    }

    @Test
    void crear_entidadInexistente_noEncontrado() {
        assertThrows(NoEncontradoException.class, () -> gestor.crearNecesidad(recurrente(null), ID_INEXISTENTE));
    }

    @Test
    void crear_subcategoriaInexistente_noAgrega() {
        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.crearNecesidad(extraordinaria("Inexistente", 30f), ID_ENTIDAD));
        assertTrue(entidad.getNecesidades().isEmpty());

        Necesidad creada = gestor.crearNecesidad(extraordinaria("Leche", 30f), ID_ENTIDAD);
        assertNotNull(creada.getId());
        assertEquals(1, entidad.getNecesidades().size());
    }

    @Test
    void crear_fraccionEnUnidad_invalido() {
        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.crearNecesidad(extraordinaria("Pan", 2.5f), ID_ENTIDAD));
        assertTrue(entidad.getNecesidades().isEmpty());
    }

    // --- Eliminar, reactivar y obtener

    @Test
    void eliminar_desactivaYSePuedeReactivar() {
        Necesidad creada = gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);

        gestor.eliminarNecesidad(creada.getId());
        assertFalse(gestor.obtenerNecesidad(creada.getId()).isActiva());

        gestor.reactivarNecesidad(creada.getId());
        assertTrue(gestor.obtenerNecesidad(creada.getId()).isActiva());
    }

    @Test
    void idInexistente_noEncontrado() {
        UUID inexistente = UUID.randomUUID();
        assertThrows(NoEncontradoException.class, () -> gestor.obtenerNecesidad(inexistente));
        assertThrows(NoEncontradoException.class, () -> gestor.eliminarNecesidad(inexistente));
        assertThrows(NoEncontradoException.class, () -> gestor.reactivarNecesidad(inexistente));
    }

    // --- Modificar

    @Test
    void modificarRecurrente_cambiaDescripcionCantidadYTipo() {
        Necesidad creada = gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);

        gestor.modificarNecesidad(new ModificarNecesidadRecurrenteDto(
            creada.getId(), "Leche entera", 80f, TipoPeriodo.SEMANAL));

        NecesidadRecurrente necesidad = (NecesidadRecurrente) gestor.obtenerNecesidad(creada.getId());
        assertEquals("Leche entera", necesidad.getDescripcion());
        assertEquals(80f, necesidad.getCantidadSolicitada());
        assertEquals(TipoPeriodo.SEMANAL, necesidad.getTipoPeriodo());
    }

    @Test
    void modificarRecurrente_sinTipo_mantieneElActual() {
        Necesidad creada = gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);

        gestor.modificarNecesidad(new ModificarNecesidadRecurrenteDto(
            creada.getId(), "Otra descripción", 60f, null));

        assertEquals(TipoPeriodo.MENSUAL, ((NecesidadRecurrente) gestor.obtenerNecesidad(creada.getId())).getTipoPeriodo());
    }

    @Test
    void modificarExtraordinaria_cambiaDescripcionYCantidad() {
        Necesidad creada = gestor.crearNecesidad(extraordinaria("Leche", 30f), ID_ENTIDAD);

        gestor.modificarNecesidad(new ModificarNecesidadExtraordinariaDto(creada.getId(), "Más abrigos", 40f));

        NecesidadExtraordinaria necesidad = (NecesidadExtraordinaria) gestor.obtenerNecesidad(creada.getId());
        assertEquals("Más abrigos", necesidad.getDescripcion());
        assertEquals(40f, necesidad.getCantidadSolicitada());
        assertEquals("Emergencia", necesidad.getSituacion());
    }

    @Test
    void modificar_tipoEquivocado_invalido() {
        Necesidad recurrente = gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);
        Necesidad extraordinaria = gestor.crearNecesidad(extraordinaria("Leche", 30f), ID_ENTIDAD);

        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.modificarNecesidad(new ModificarNecesidadRecurrenteDto(extraordinaria.getId(), "x", 10f, null)));
        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.modificarNecesidad(new ModificarNecesidadExtraordinariaDto(recurrente.getId(), "x", 10f)));
    }

    @Test
    void modificar_cantidadInvalida_noCambiaNada() {
        Necesidad creada = gestor.crearNecesidad(extraordinaria("Pan", 10f), ID_ENTIDAD);

        assertThrows(SolicitudInvalidaException.class,
            () -> gestor.modificarNecesidad(
                new ModificarNecesidadExtraordinariaDto(creada.getId(), "Descripción nueva", 2.5f)));

        Necesidad necesidad = gestor.obtenerNecesidad(creada.getId());
        assertEquals("Abrigos por ola de frío", necesidad.getDescripcion());
        assertEquals(10f, necesidad.getCantidadSolicitada());
    }

    // --- Listados e historial

    @Test
    void listar_filtraPorActivaYSatisfecha() {
        Necesidad recurrente = gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);
        Necesidad extraordinaria = gestor.crearNecesidad(extraordinaria("Leche", 30f), ID_ENTIDAD);
        gestor.eliminarNecesidad(recurrente.getId());

        assertEquals(List.of(extraordinaria.getId()), ids(gestor.listarNecesidades(true, null)));
        assertEquals(List.of(recurrente.getId()), ids(gestor.listarNecesidades(false, null)));
        assertEquals(List.of(recurrente.getId(), extraordinaria.getId()), ids(gestor.listarNecesidades(null, false)));
        assertTrue(gestor.listarNecesidades(null, true).isEmpty());
    }

    @Test
    void listar_soloDeEsaEntidad() {
        Necesidad recurrente = gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);
        Necesidad extraordinaria = gestor.crearNecesidad(extraordinaria("Leche", 30f), ID_ENTIDAD);

        assertEquals(List.of(recurrente.getId(), extraordinaria.getId()),
            ids(gestor.listarNecesidadesDeEntidad(ID_ENTIDAD, null, null)));
        assertThrows(NoEncontradoException.class,
            () -> gestor.listarNecesidadesDeEntidad(ID_INEXISTENTE, null, null));
    }

    @Test
    void historial_soloRecurrentes() {
        Necesidad recurrente = gestor.crearNecesidad(recurrente(null), ID_ENTIDAD);
        Necesidad extraordinaria = gestor.crearNecesidad(extraordinaria("Leche", 30f), ID_ENTIDAD);

        assertTrue(gestor.obtenerHistorialPeriodos(recurrente.getId()).isEmpty());
        assertThrows(SolicitudInvalidaException.class, () -> gestor.obtenerHistorialPeriodos(extraordinaria.getId()));
    }

    // --- Cierre de períodos

    private NecesidadRecurrente semanal(long id, LocalDate inicio) {
        return new NecesidadRecurrente(new UUID(0, id), LECHE, "desc", TipoPeriodo.SEMANAL, inicio, 50f, gestorAsignacion);
    }

    @Test
    void finalizarPeriodos_guardaSoloLosCerrados() {
        LocalDate hoy = LocalDate.now();
        NecesidadRecurrente vencida = semanal(1, hoy.minusWeeks(3));
        NecesidadRecurrente vigente = semanal(2, hoy);
        NecesidadRecurrente desactivada = semanal(3, hoy.minusWeeks(3));
        desactivada.desactivar();
        NecesidadExtraordinaria extraordinaria =
            new NecesidadExtraordinaria(new UUID(0, 4), LECHE, "desc", 30f, "situacion", gestorAsignacion);
        List.<Necesidad>of(vencida, vigente, desactivada, extraordinaria).forEach(necesidades::precargar);

        gestor.finalizarPeriodosVencidos();

        assertEquals(1, vencida.getHistorialPeriodos().size());
        assertTrue(vencida.getPeriodoActual().contiene(hoy));
        assertTrue(vigente.getHistorialPeriodos().isEmpty());
        assertTrue(desactivada.getHistorialPeriodos().isEmpty());
        assertEquals(hoy.minusWeeks(3), desactivada.getPeriodoActual().getInicioPeriodo());
        assertEquals(1, necesidades.guardados());
    }

    @Test
    void obtener_periodoVencido_loCierra() {
        NecesidadRecurrente vencida = semanal(1, LocalDate.now().minusWeeks(3));
        necesidades.precargar(vencida);

        gestor.obtenerNecesidad(vencida.getId());

        assertEquals(1, vencida.getHistorialPeriodos().size());
        assertEquals(1, necesidades.guardados());
    }

    private List<UUID> ids(List<Necesidad> necesidades) {
        return necesidades.stream().map(Necesidad::getId).toList();
    }

    /** Repositorio de prueba: guarda las necesidades en orden de alta y cuenta cuántas veces se guardó. */
    private static class NecesidadesEnMemoria implements NecesidadRepository {
        private final Map<UUID, Necesidad> porId = new LinkedHashMap<>();
        private int guardados;

        /** Deja una necesidad ya "existente" sin contarla como guardado. */
        void precargar(Necesidad necesidad) {
            porId.put(necesidad.getId(), necesidad);
        }

        int guardados() {
            return guardados;
        }

        @Override
        public Necesidad guardar(Necesidad necesidad) {
            guardados++;
            porId.put(necesidad.getId(), necesidad);
            return necesidad;
        }

        @Override
        public Optional<Necesidad> buscarPorId(UUID id) {
            return Optional.ofNullable(porId.get(id));
        }

        @Override
        public List<Necesidad> buscarTodas() {
            return List.copyOf(porId.values());
        }

        @Override
        public List<Necesidad> buscarPorEntidades(java.util.Collection<UUID> idsEntidades) {
            return porId.values().stream()
                .filter(n -> n.entidadBeneficiaria() != null && idsEntidades.contains(n.entidadBeneficiaria().getId()))
                .toList();
        }

        @Override
        public List<Necesidad> buscarPorEntidad(UUID idEntidad) {
            return porId.values().stream()
                .filter(n -> n.entidadBeneficiaria() != null && idEntidad.equals(n.entidadBeneficiaria().getId()))
                .toList();
        }

        @Override
        public List<NecesidadRecurrente> buscarRecurrentes() {
            return porId.values().stream()
                .filter(NecesidadRecurrente.class::isInstance)
                .map(NecesidadRecurrente.class::cast)
                .toList();
        }
    }
}
