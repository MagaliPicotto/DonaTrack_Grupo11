package com.donaciones.serviciodonacionesydonantes.entidad.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.entidad.repositories.EntidadBeneficiariaRepository;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.NecesidadExtraordinaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.repositories.NecesidadRepository;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

class GestorEntidadesBeneficiariasTest {
    private final NecesidadRepository necesidadRepository = mock(NecesidadRepository.class);
    private final GestorPersonas gestorPersonas = mock(GestorPersonas.class);
    private final GestorEntidadesBeneficiarias gestor =
        new GestorEntidadesBeneficiarias(new RepositorioEnMemoria(), necesidadRepository, gestorPersonas);

    private EntidadBeneficiaria entidad(String cuit) {
        PersonaJuridica personaJuridica = mock(PersonaJuridica.class);
        when(personaJuridica.getDocumento()).thenReturn(new Documento(TipoDocumento.CUIT, cuit));
        return new EntidadBeneficiaria(personaJuridica, null);
    }

    @Test
    void crear_conservaCuitYRazonSocial() {
        PersonaJuridica persona = mock(PersonaJuridica.class);
        when(persona.getDocumento()).thenReturn(new Documento(TipoDocumento.CUIT, "30111111111"));
        when(persona.getRazonSocial()).thenReturn("Comedor Norte");

        EntidadBeneficiaria creada = gestor.crear(new EntidadBeneficiaria(persona, null));

        assertSame(persona, creada.getPersonaJuridica());
        assertEquals("30111111111", creada.getPersonaJuridica().getDocumento().getDetalle());
        assertEquals("Comedor Norte", creada.getPersonaJuridica().getRazonSocial());
    }

    @Test
    void crear_validaQueTengaMail() {
        PersonaJuridica persona = mock(PersonaJuridica.class);
        when(persona.getDocumento()).thenReturn(new Documento(TipoDocumento.CUIT, "30222222222"));

        gestor.crear(new EntidadBeneficiaria(persona, null));

        verify(persona).exigirMail();
    }

    @Test
    void crear_sinMail_400() {
        PersonaJuridica persona = mock(PersonaJuridica.class);
        when(persona.getDocumento()).thenReturn(new Documento(TipoDocumento.CUIT, "30333333333"));
        doThrow(new SolicitudInvalidaException("sin mail")).when(persona).exigirMail();

        assertThrows(SolicitudInvalidaException.class, () -> gestor.crear(new EntidadBeneficiaria(persona, null)));
    }

    private static PersonaJuridica conContactos(com.donaciones.serviciodonacionesydonantes.persona.models.Contacto... contactos) {
        return new PersonaJuridica(new ArrayList<>(List.of(contactos)),
            new com.donaciones.serviciodonacionesydonantes.persona.models.Direccion("Calle", 1, "CABA", "Buenos Aires", "Argentina", null, null),
            new Documento(TipoDocumento.CUIT, "30444444444"), "Comedor", new ArrayList<>(), null, "Comedor");
    }

    @Test
    void cambiarContactos_reemplazaTelefonoYCorreoYAvisaElCambioDeEmail() {
        PersonaJuridica persona = conContactos(
            new com.donaciones.serviciodonacionesydonantes.persona.models.Contacto(
                com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto.MAIL, "viejo@comedor.org", true));

        gestor.cambiarContactos(persona, List.of(
            new com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto("MAIL", "nuevo@comedor.org", true),
            new com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto("SMS", "1144445555", false)));

        assertEquals(2, persona.getContactos().size());
        assertEquals("nuevo@comedor.org", persona.emailDeContacto());
        assertEquals("1144445555", persona.getContactos().get(1).getDetalle());
        verify(gestorPersonas).alCambiarEmail(persona, "viejo@comedor.org", "nuevo@comedor.org");
    }

    @Test
    void cambiarContactos_siAutenticacionRechazaElEmail_noCambiaNada() {
        PersonaJuridica persona = conContactos(
            new com.donaciones.serviciodonacionesydonantes.persona.models.Contacto(
                com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto.MAIL, "viejo@comedor.org", true));
        doThrow(new ConflictoException("ya existe")).when(gestorPersonas)
            .alCambiarEmail(persona, "viejo@comedor.org", "otro@comedor.org");

        assertThrows(ConflictoException.class, () -> gestor.cambiarContactos(persona, List.of(
            new com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto("MAIL", "otro@comedor.org", true))));

        assertEquals("viejo@comedor.org", persona.emailDeContacto());
        assertEquals(1, persona.getContactos().size());
    }

    @Test
    void crear_idsDistintos() {
        EntidadBeneficiaria primera = gestor.crear(entidad("30111111111"));
        EntidadBeneficiaria segunda = gestor.crear(entidad("30222222222"));

        assertNotNull(primera.getId());
        assertNotNull(segunda.getId());
        assertNotEquals(primera.getId(), segunda.getId());
        assertSame(segunda, gestor.obtenerPorId(segunda.getId()));
    }

    @Test
    void crear_cuitRepetido_conflicto() {
        gestor.crear(entidad("30111111111"));

        assertThrows(ConflictoException.class, () -> gestor.crear(entidad("30111111111")));
        assertEquals(1, gestor.getEntidadesBeneficiarias().size());
    }

    @Test
    void obtener_inexistente_noEncontrado() {
        assertThrows(NoEncontradoException.class, () -> gestor.obtenerPorId(UUID.randomUUID()));
    }

    @Test
    void documento_propioPasa_ajenoConflicto() {
        EntidadBeneficiaria primera = gestor.crear(entidad("30111111111"));
        gestor.crear(entidad("30222222222"));

        gestor.validarDocumentoDisponible("30111111111", primera.getId());
        assertThrows(ConflictoException.class,
            () -> gestor.validarDocumentoDisponible("30222222222", primera.getId()));
    }

    @Test
    void reactivar_dadaDeBaja_quedaActivaYHabilitaElUsuario() {
        EntidadBeneficiaria entidad = gestor.crear(entidad("30111111111"));
        gestor.darDeBaja(entidad.getId());

        gestor.reactivar(entidad.getId());

        assertEquals(null, entidad.getFechaBaja());
        verify(gestorPersonas).alReactivar(entidad.getPersonaJuridica());
    }

    @Test
    void reactivar_activa_409() {
        EntidadBeneficiaria entidad = gestor.crear(entidad("30111111111"));

        assertThrows(ConflictoException.class, () -> gestor.reactivar(entidad.getId()));
        verify(gestorPersonas, org.mockito.Mockito.never()).alReactivar(org.mockito.ArgumentMatchers.any());
    }

    @Test
    void reactivar_siAutenticacionFalla_sigueDadaDeBaja() {
        EntidadBeneficiaria entidad = gestor.crear(entidad("30111111111"));
        gestor.darDeBaja(entidad.getId());
        doThrow(new RuntimeException("keycloak caído")).when(gestorPersonas).alReactivar(entidad.getPersonaJuridica());

        assertThrows(RuntimeException.class, () -> gestor.reactivar(entidad.getId()));

        assertNotNull(entidad.getFechaBaja());
    }

    @Test
    void darDeBaja_laMarcaYLaSacaDeLasQueParticipanDeLaAsignacion() {
        EntidadBeneficiaria entidad = gestor.crear(entidad("30111111111"));

        gestor.darDeBaja(entidad.getId());

        assertNotNull(gestor.obtenerPorId(entidad.getId()).getFechaBaja());
        assertTrue(gestor.getEntidadesBeneficiarias().isEmpty());
        assertThrows(ConflictoException.class, () -> gestor.darDeBaja(entidad.getId()));
    }

    @Test
    void darDeBaja_conNecesidades_igualSeDaDeBajaYLasConserva() {
        EntidadBeneficiaria entidad = gestor.crear(entidad("30111111111"));
        Necesidad necesidad = unaNecesidad();
        when(necesidadRepository.buscarPorEntidad(entidad.getId())).thenReturn(List.of(necesidad));

        gestor.darDeBaja(entidad.getId());

        assertEquals(List.of(necesidad), gestor.obtenerPorId(entidad.getId()).getNecesidades());
    }

    @Test
    void obtener_cargaNecesidades() {
        EntidadBeneficiaria entidad = gestor.crear(entidad("30111111111"));
        Necesidad necesidad = unaNecesidad();
        when(necesidadRepository.buscarPorEntidad(entidad.getId())).thenReturn(List.of(necesidad));

        assertEquals(List.of(necesidad), gestor.obtenerPorId(entidad.getId()).getNecesidades());
    }

    @Test
    void darDeBaja_inexistente_noEncontrado() {
        assertThrows(NoEncontradoException.class, () -> gestor.darDeBaja(UUID.randomUUID()));
    }


    private Necesidad unaNecesidad() {
        Subcategoria leche = new Subcategoria("Leche", UnidadMedida.LITRO);
        return new NecesidadExtraordinaria(UUID.randomUUID(), leche, "desc", 10f, "situacion", mock(GestorAsignacion.class));
    }


    /** Repositorio de prueba: guarda las entidades en una lista, igual que el gestor en memoria de antes. */
    private static class RepositorioEnMemoria implements EntidadBeneficiariaRepository {
        @Override
        public Optional<EntidadBeneficiaria> buscarPorIdPersona(UUID idPersona) {
            return Optional.empty();
        }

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
        public List<EntidadBeneficiaria> buscarPagina(String texto, Boolean bajas,
                com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado orden, int pagina, int tamanio) {
            throw new UnsupportedOperationException("No se usa en estos tests");
        }

        @Override
        public long contar(String texto, Boolean bajas) {
            throw new UnsupportedOperationException("No se usa en estos tests");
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
