package com.donaciones.serviciodonacionesydonantes.entidad.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

class GestorEntidadesBeneficiariasTest {
    private final GestorEntidadesBeneficiarias gestor = new GestorEntidadesBeneficiarias(new RepositorioEnMemoria());

    private EntidadBeneficiaria entidad(String cuit) {
        PersonaJuridica personaJuridica = mock(PersonaJuridica.class);
        when(personaJuridica.getDocumento()).thenReturn(new Documento(TipoDocumento.CUIT, cuit));
        return new EntidadBeneficiaria(personaJuridica, null);
    }

    @Test
    void crear_asignaIdsDistintos() {
        EntidadBeneficiaria primera = gestor.crear(entidad("30111111111"));
        EntidadBeneficiaria segunda = gestor.crear(entidad("30222222222"));

        assertNotNull(primera.getId());
        assertNotNull(segunda.getId());
        assertNotEquals(primera.getId(), segunda.getId());
        assertSame(segunda, gestor.obtenerPorId(segunda.getId()));
    }

    @Test
    void crear_conUnCuitRepetidoEsConflicto() {
        gestor.crear(entidad("30111111111"));

        assertThrows(ConflictoException.class, () -> gestor.crear(entidad("30111111111")));
        assertEquals(1, gestor.getEntidadesBeneficiarias().size());
    }

    @Test
    void obtenerPorId_inexistenteEsNoEncontrado() {
        assertThrows(NoEncontradoException.class, () -> gestor.obtenerPorId(UUID.randomUUID()));
    }

    @Test
    void validarDocumentoDisponible_permiteElPropioCuitYRechazaElDeOtraEntidad() {
        EntidadBeneficiaria primera = gestor.crear(entidad("30111111111"));
        gestor.crear(entidad("30222222222"));

        gestor.validarDocumentoDisponible("30111111111", primera.getId());
        assertThrows(ConflictoException.class,
            () -> gestor.validarDocumentoDisponible("30222222222", primera.getId()));
    }

    @Test
    void eliminar_desactivaSusNecesidadesYSacaLaEntidad() {
        EntidadBeneficiaria entidad = gestor.crear(entidad("30111111111"));
        Subcategoria leche = new Subcategoria("Leche", UnidadMedida.LITRO);
        NecesidadExtraordinaria necesidad =
            new NecesidadExtraordinaria(UUID.randomUUID(), leche, "desc", 10f, "situacion", mock(GestorAsignacion.class));
        entidad.agregarNecesidad(necesidad);

        gestor.eliminar(entidad.getId());

        assertFalse(necesidad.isActiva());
        assertThrows(NoEncontradoException.class, () -> gestor.obtenerPorId(entidad.getId()));
    }

    @Test
    void eliminar_inexistenteEsNoEncontrado() {
        assertThrows(NoEncontradoException.class, () -> gestor.eliminar(UUID.randomUUID()));
    }

    @Test
    void obtenerDonacionesAsignadas_traeSoloLasDeEsaEntidad() {
        EntidadBeneficiaria unaEntidad = gestor.crear(entidad("30111111111"));
        EntidadBeneficiaria otraEntidad = gestor.crear(entidad("30222222222"));
        DonacionIndependiente donacionDeUna = mock(DonacionIndependiente.class);
        DonacionIndependiente donacionDeOtra = mock(DonacionIndependiente.class);
        List<Asignacion> asignaciones = List.of(
            asignacion(unaEntidad, donacionDeUna),
            asignacion(otraEntidad, donacionDeOtra));

        List<DonacionIndependiente> donaciones = gestor.obtenerDonacionesAsignadas(unaEntidad.getId(), asignaciones);

        assertEquals(1, donaciones.size());
        assertTrue(donaciones.contains(donacionDeUna));
        assertThrows(NoEncontradoException.class,
            () -> gestor.obtenerDonacionesAsignadas(UUID.randomUUID(), asignaciones));
    }

    private Asignacion asignacion(EntidadBeneficiaria entidad, DonacionIndependiente donacion) {
        Asignacion asignacion = mock(Asignacion.class);
        when(asignacion.getEntidad()).thenReturn(entidad);
        when(asignacion.getDonacion()).thenReturn(donacion);
        when(asignacion.getFecha()).thenReturn(LocalDateTime.now());
        return asignacion;
    }

    /** Repositorio de prueba: guarda las entidades en una lista, igual que el gestor en memoria de antes. */
    private static class RepositorioEnMemoria implements EntidadBeneficiariaRepository {
        private final List<EntidadBeneficiaria> entidades = new ArrayList<>();

        private static String cuit(EntidadBeneficiaria e) {
            return e.getPersonaJuridica().getDocumento().getDetalle();
        }

        @Override
        public EntidadBeneficiaria guardar(EntidadBeneficiaria entidad) {
            entidades.removeIf(e -> e.equals(entidad));
            entidades.add(entidad);
            return entidad;
        }

        @Override
        public Optional<EntidadBeneficiaria> buscarPorId(UUID id) {
            return entidades.stream().filter(e -> e.getId().equals(id)).findFirst();
        }

        @Override
        public List<EntidadBeneficiaria> buscarTodas() {
            return List.copyOf(entidades);
        }

        @Override
        public Optional<EntidadBeneficiaria> buscarPorCuit(String cuit) {
            return entidades.stream().filter(e -> cuit(e).equalsIgnoreCase(cuit)).findFirst();
        }

        @Override
        public boolean existePorCuit(String cuit, UUID idExcluido) {
            return entidades.stream()
                .anyMatch(e -> cuit(e).equalsIgnoreCase(cuit) && (idExcluido == null || !e.getId().equals(idExcluido)));
        }

        @Override
        public void eliminar(EntidadBeneficiaria entidad) {
            entidades.remove(entidad);
        }

        @Override
        public boolean eliminarPorId(UUID id) {
            return entidades.removeIf(e -> e.getId().equals(id));
        }
    }
}
