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
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
            new AsignacionPosibleRepositoryEnMemoria(), new AsignacionRepositoryEnMemoria(),
            mock(GestorDonaciones.class), mock(AvisadorAsignacion.class));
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
    void generar_conPendientes_soloEsas() {
        NecesidadExtraordinaria pendiente = necesidad(1, LECHE, 50f, 0f);
        NecesidadExtraordinaria satisfecha = necesidad(2, LECHE, 20f, 20f);
        hayEntidades(entidadCon(pendiente), entidadCon(satisfecha));

        assertEquals(List.of(id(1)), ids(generadas()));
    }

    @Test
    void generar_sinPendientes_ofreceSatisfechas() {
        NecesidadExtraordinaria satisfecha = necesidad(1, LECHE, 20f, 25f);
        hayEntidades(entidadCon(satisfecha));

        assertEquals(List.of(id(1)), ids(generadas()));
    }

    @Test
    void generar_desactivada_noLaOfrece() {
        NecesidadExtraordinaria desactivada = necesidad(1, LECHE, 50f, 0f);
        desactivada.desactivar();
        hayEntidades(entidadCon(desactivada));

        assertTrue(generadas().isEmpty());
    }

    @Test
    void generar_otraSubcategoria_noLaOfrece() {
        hayEntidades(entidadCon(necesidad(1, PAN, 50f, 0f)));

        assertTrue(generadas().isEmpty());
    }

    @Test
    void generar_dosNecesidades_unaOpcionPorCadaUna() {
        hayEntidades(entidadCon(necesidad(1, LECHE, 50f, 0f), necesidad(2, LECHE, 30f, 0f)));

        assertEquals(List.of(id(1), id(2)), ids(generadas()));
    }

    @Test
    void generar_recurrenteFutura_noLaOfrece() {
        NecesidadRecurrente futura = new NecesidadRecurrente(
            id(1), LECHE, "desc", TipoPeriodo.MENSUAL, LocalDate.now().plusDays(10), 50f, cobertura);
        NecesidadRecurrente vigente = new NecesidadRecurrente(
            id(2), LECHE, "desc", TipoPeriodo.MENSUAL, LocalDate.now(), 50f, cobertura);
        hayEntidades(entidadCon(futura), entidadCon(vigente));

        assertEquals(List.of(id(2)), ids(generadas()));
    }

    @Test
    void compatibilidad_ordenaPorFaltante() {
        NecesidadExtraordinaria casiCubierta = necesidad(1, LECHE, 100f, 95f);
        NecesidadExtraordinaria sinCubrir = necesidad(2, LECHE, 20f, 0f);

        List<AsignacionPosible> ranking = new CompatibilidadSemantica().armarRanking(
            donacion, List.of(entidadCon(casiCubierta), entidadCon(sinCubrir)), false);

        assertEquals(List.of(id(2), id(1)), ids(ranking));
    }

    @Test
    void generar_conFilasPrevias_noRepite() {
        hayEntidades(entidadCon(necesidad(1, LECHE, 50f, 0f)));

        assertEquals(1, generadas().size());
        assertTrue(generador.generarAsignacionesPosibles().isEmpty());
        assertEquals(1, gestorAsignacion.listarPosibles(ID_DONACION).size());
    }

    @Test
    void asignar_fueraDeOpciones_invalido() {
        hayEntidades(entidadCon(necesidad(1, LECHE, 50f, 0f)));
        generadas();

        assertThrows(SolicitudInvalidaException.class,
                () -> gestorAsignacion.asignar(ID_DONACION, id(99)));
    }

    @Test
    void asignar_desactivadaDespues_conflicto() {
        NecesidadExtraordinaria necesidad = necesidad(1, LECHE, 50f, 0f);
        hayEntidades(entidadCon(necesidad));
        AsignacionPosible posible = generadas().get(0);

        necesidad.desactivar();

        assertThrows(ConflictoException.class, posible::asignar);
    }

    @Test
    void generar_hasta10_ofreceLasDeAmbosRankings() {
        hayEntidades(
            entidadCon(necesidad(1, LECHE, 100f, 0f)),
            entidadCon(necesidad(2, LECHE, 5f, 0f))
        );

        assertEquals(List.of(id(1), id(2)), ids(generadas()));
    }

    @Test
    void generar_masDe10_ofreceSoloLaInterseccion() {
        List<EntidadBeneficiaria> entidades = new ArrayList<>();
        for (int i = 0; i < 12; i++) {
            float solicitada = i <= 1 ? 1f : i >= 10 ? 80f + i : 50f;
            entidades.add(entidadCon(necesidad(i, LECHE, solicitada, 0f)));
        }
        when(gestorEntidades.getEntidadesBeneficiarias()).thenReturn(entidades);

        assertEquals(
            List.of(id(2), id(3), id(4), id(5), id(6), id(7), id(8), id(9)),
            ids(generadas())
        );
    }

    @Test
    void generar_interseccionVacia_ofreceLaUnion() {
        List<EntidadBeneficiaria> entidades = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            float solicitada = i < 10 ? 1f : 100f + i;
            entidades.add(entidadCon(necesidad(i, LECHE, solicitada, 0f)));
        }
        when(gestorEntidades.getEntidadesBeneficiarias()).thenReturn(entidades);

        List<UUID> ofrecidas = ids(generadas());

        assertEquals(20, ofrecidas.size());
        assertTrue(ofrecidas.containsAll(List.of(id(0), id(9), id(10), id(19))));
    }
}
