package com.donaciones.serviciodonacionesydonantes.donante.services;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.donante.dto.ContactoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.CrearDonanteDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DireccionDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.DocumentoDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaDto;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaHumanaRequestDTO;
import com.donaciones.serviciodonacionesydonantes.donante.dto.PersonaJuridicaRequestDTO;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.repositories.DonanteRepository;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoJuridico;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;
import com.donaciones.serviciodonacionesydonantes.persona.services.GestorPersonas;

class DonanteServiceTest {

    private final RepositorioEnMemoria repositorio = new RepositorioEnMemoria();
    private final ClienteServicioIncentivos incentivos = mock(ClienteServicioIncentivos.class);
    private final NotificacionClient notificaciones = mock(NotificacionClient.class);
    private final GestorPersonas sincronizador = mock(GestorPersonas.class);
    private final DonanteService servicio = new DonanteService(repositorio, incentivos, notificaciones, sincronizador);

    @Test
    void crearHumana_guardaAtributosPidePerfilYBienvenida() {
        UUID id = servicio.crear(humana("12345678", "Ana", "Perez", 1234));

        Donante guardado = repositorio.unico();
        PersonaHumana persona = (PersonaHumana) guardado.getPersona();

        assertEquals(id, guardado.getId());
        assertEquals("Ana", persona.getNombre());
        assertEquals("Perez", persona.getApellido());
        assertEquals(LocalDate.of(1990, 1, 1), persona.getFechaNacimiento());
        assertEquals(Genero.FEMENINO, persona.getGenero());
        assertEquals(TipoDocumento.DNI, persona.getDocumento().getTipo());
        assertEquals("12345678", persona.getDocumento().getDetalle());
        assertEquals(TipoContacto.MAIL, persona.getContactos().get(0).getTipo());
        assertEquals("ana@mail.com", persona.getContactos().get(0).getDetalle());
        assertEquals("Corrientes", persona.getDireccion().getCalle());
        assertEquals(1234, persona.getDireccion().getNumero());
        verify(incentivos).crearPerfilIncentivo(id);
        verify(notificaciones).enviarNotificacion(any(), argThat(mensaje -> mensaje.contains("Ana")));
    }

    @Test
    void crearJuridica_guardaRazonSocialTipoRubroYRepresentante() {
        servicio.crear(juridica(false));

        PersonaJuridica persona = (PersonaJuridica) repositorio.unico().getPersona();

        assertEquals("Empresa SA", persona.getRazonSocial());
        assertEquals(TipoJuridico.EMPRESA, persona.getTipo());
        assertEquals("Alimentos", persona.getRubro());
        assertEquals(TipoDocumento.CUIT, persona.getDocumento().getTipo());
        assertEquals("30712345678", persona.getDocumento().getDetalle());
        assertEquals(1, persona.getRepresentantes().size());
        assertEquals("Luis", persona.getRepresentantes().get(0).getNombre());
        assertEquals("Suipacha", persona.getRepresentantes().get(0).getDireccion().getCalle());
    }

    @Test
    void darDeBaja_marcaLaFechaYDaDeBajaElPerfilDeIncentivos() {
        UUID id = servicio.crear(humana("12345678", "Ana", "Perez", 1234));

        servicio.darDeBaja(id);

        assertNotNull(servicio.buscarPorId(id).getFechaBaja());
        verify(incentivos).darDeBajaPerfil(id);
        assertThrows(ConflictoException.class, () -> servicio.darDeBaja(id));
    }

    @Test
    void darDeBaja_siIncentivosFalla_igualQuedaDadoDeBaja() {
        UUID id = servicio.crear(humana("12345678", "Ana", "Perez", 1234));
        doThrow(new RuntimeException("caído")).when(incentivos).darDeBajaPerfil(id);

        servicio.darDeBaja(id);

        assertNotNull(servicio.buscarPorId(id).getFechaBaja());
    }

    @Test
    void reactivar_dadoDeBaja_quedaActivoHabilitaElUsuarioYRecreaElPerfil() {
        UUID id = servicio.crear(humana("12345678", "Ana", "Perez", 1234));
        servicio.darDeBaja(id);
        Donante donante = servicio.buscarPorId(id);

        servicio.reactivar(id);

        assertNull(donante.getFechaBaja());
        assertFalse(donante.estaDadoDeBaja());
        verify(sincronizador).alReactivar(donante.getPersona());
        verify(incentivos, times(2)).crearPerfilIncentivo(id);
    }

    @Test
    void reactivar_activo_409() {
        UUID id = servicio.crear(humana("12345678", "Ana", "Perez", 1234));

        assertThrows(ConflictoException.class, () -> servicio.reactivar(id));
        verify(sincronizador, never()).alReactivar(any());
    }

    @Test
    void reactivar_siAutenticacionFalla_sigueDadoDeBaja() {
        UUID id = servicio.crear(humana("12345678", "Ana", "Perez", 1234));
        servicio.darDeBaja(id);
        Donante donante = servicio.buscarPorId(id);
        doThrow(new RuntimeException("keycloak caído")).when(sincronizador).alReactivar(donante.getPersona());

        assertThrows(RuntimeException.class, () -> servicio.reactivar(id));

        assertNotNull(donante.getFechaBaja());
        verify(incentivos, times(1)).crearPerfilIncentivo(id);
    }

    @Test
    void reactivar_inexistente_404() {
        assertThrows(com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException.class,
                () -> servicio.reactivar(UUID.randomUUID()));
    }

    @Test
    void crear_tipoInvalido_noGuarda() {
        CrearDonanteDTO pedido = new CrearDonanteDTO(
            "OTRO",
            new PersonaHumanaRequestDTO("Ana", "Perez", LocalDate.of(1990, 1, 1), Genero.FEMENINO),
            null,
            persona("DNI", "12345678", 10)
        );

        assertThrows(IllegalArgumentException.class, () -> servicio.crear(pedido));
        assertEquals(0, repositorio.cantidad());
    }

    @Test
    void crear_documentoRepetido_devuelveNullYNoVuelveACrear() {
        CrearDonanteDTO pedido = humana("12345678", "Ana", "Perez", 10);

        UUID primero = servicio.crear(pedido);
        UUID segundo = servicio.crear(pedido);

        assertNotNull(primero);
        assertNull(segundo);
        assertEquals(1, repositorio.cantidad());
        verify(incentivos, times(1)).crearPerfilIncentivo(any());
    }

    @Test
    void crear_numeroDeDireccionNulo_quedaEnCero() {
        servicio.crear(humana("12345678", "Ana", "Perez", null));

        assertEquals(0, repositorio.unico().getPersona().getDireccion().getNumero());
    }

    @Test
    void crearJuridica_representanteSinDireccion_usaLaDeLaJuridica() {
        servicio.crear(juridica(true));

        PersonaJuridica persona = (PersonaJuridica) repositorio.unico().getPersona();
        assertSame(persona.getDireccion(), persona.getRepresentantes().get(0).getDireccion());
    }

    @Test
    void crearJuridica_representanteSinGeneroNiFechaDeNacimiento_seGuarda() {
        // Así lo manda el front del admin: del representante solo pide el nombre.
        CrearDonanteDTO request = new CrearDonanteDTO(
            "JURIDICA",
            null,
            new PersonaJuridicaRequestDTO(
                "Empresa SA",
                List.of(new PersonaHumanaRequestDTO("Luis", "Gomez", null, null)),
                "EMPRESA",
                "Alimentos"
            ),
            persona("CUIT", "30712345678", 100)
        );

        servicio.crear(request);

        PersonaJuridica persona = (PersonaJuridica) repositorio.unico().getPersona();
        assertEquals("Luis", persona.getRepresentantes().get(0).getNombre());
        assertNull(persona.getRepresentantes().get(0).getGenero());
    }

    @Test
    void crearJuridica_representanteConDocumentoYCorreo_seGuardan() {
        servicio.crear(juridicaConRepresentante("30712345679", "28111222", "luis@empresa.com"));

        PersonaHumana representante = ((PersonaJuridica) repositorio.unico().getPersona()).getRepresentantes().get(0);
        assertEquals(TipoDocumento.DNI, representante.getDocumento().getTipo());
        assertEquals("28111222", representante.getDocumento().getDetalle());
        assertEquals("luis@empresa.com", representante.emailDeContacto());
        assertEquals(LocalDate.of(1980, 5, 5), representante.getFechaNacimiento());
        assertEquals(Genero.MASCULINO, representante.getGenero());
    }

    @Test
    void crearJuridica_representanteConElDocumentoDeOtroDonante_409() {
        servicio.crear(humana("28111222", "Luis", "Gomez", 10));

        assertThrows(ConflictoException.class,
            () -> servicio.crear(juridicaConRepresentante("30712345679", "28111222", null)));
        assertEquals(1, repositorio.cantidad());
    }

    @Test
    void modificarJuridica_representanteConElMismoDocumento_seActualizaSinDuplicarse() {
        UUID id = servicio.crear(juridicaConRepresentante("30712345679", "28111222", "luis@empresa.com"));
        PersonaHumana antes = ((PersonaJuridica) repositorio.unico().getPersona()).getRepresentantes().get(0);

        servicio.modificar(id, juridicaConRepresentante("30712345679", "28111222", "luis.nuevo@empresa.com"));

        List<PersonaHumana> representantes = ((PersonaJuridica) repositorio.unico().getPersona()).getRepresentantes();
        assertEquals(1, representantes.size());
        assertSame(antes, representantes.get(0));
        assertEquals("luis.nuevo@empresa.com", representantes.get(0).emailDeContacto());
    }

    @Test
    void modificarJuridica_sacarUnRepresentante_liberaSuDocumento() {
        UUID id = servicio.crear(juridicaConRepresentante("30712345679", "28111222", null));
        PersonaHumana sacado = ((PersonaJuridica) repositorio.unico().getPersona()).getRepresentantes().get(0);

        servicio.modificar(id, juridicaConRepresentante("30712345679", "33444555", null));

        assertNull(sacado.getDocumento());
        PersonaHumana nuevo = ((PersonaJuridica) repositorio.unico().getPersona()).getRepresentantes().get(0);
        assertEquals("33444555", nuevo.getDocumento().getDetalle());
    }

    private CrearDonanteDTO juridicaConRepresentante(String cuit, String dniRepresentante, String correo) {
        return new CrearDonanteDTO(
            "JURIDICA",
            null,
            new PersonaJuridicaRequestDTO(
                "Empresa SA",
                List.of(new PersonaHumanaRequestDTO("Luis", "Gomez", LocalDate.of(1980, 5, 5), Genero.MASCULINO, null,
                    new DocumentoDto("DNI", dniRepresentante), correo)),
                "EMPRESA",
                "Alimentos"
            ),
            persona("CUIT", cuit, 100)
        );
    }

    @Test
    void crear_siLaBienvenidaFalla_elAltaQueda() {
        doThrow(new RuntimeException("smtp")).when(notificaciones).enviarNotificacion(any(), any());

        UUID id = servicio.crear(humana("12345678", "Ana", "Perez", 10));

        assertNotNull(id);
        assertEquals(1, repositorio.cantidad());
        verify(incentivos).crearPerfilIncentivo(id);
    }

    @Test
    void crear_sinMail_400YNoGuarda() {
        assertThrows(SolicitudInvalidaException.class, () -> servicio.crear(humanaSinMail("50111222")));

        assertFalse(repositorio.existePorDocumento(TipoDocumento.DNI, "50111222"));
        verify(incentivos, never()).crearPerfilIncentivo(any());
    }

    @Test
    void modificar_sacandoElMail_400() {
        UUID id = servicio.crear(humana("50111223", "Ana", "Perez", 1234));

        assertThrows(SolicitudInvalidaException.class, () -> servicio.modificar(id, humanaSinMail("50111223")));
    }

    @Test
    void eliminarElUnicoMail_400() {
        UUID id = servicio.crear(humana("50111224", "Ana", "Perez", 1234));

        assertThrows(SolicitudInvalidaException.class, () -> servicio.eliminarContacto(id, TipoContacto.MAIL));
    }

    private CrearDonanteDTO humanaSinMail(String documento) {
        return new CrearDonanteDTO(
            "HUMANA",
            new PersonaHumanaRequestDTO("Ana", "Perez", LocalDate.of(1990, 1, 1), Genero.FEMENINO),
            null,
            new PersonaDto(
                List.of(new ContactoDto("WHATSAPP", "+5491155555555", true)),
                new DireccionDto("Corrientes", 1234, "CABA", "Buenos Aires", "Argentina", null, "1043"),
                new DocumentoDto("DNI", documento)
            )
        );
    }

    private CrearDonanteDTO humana(String documento, String nombre, String apellido, Integer numero) {
        return new CrearDonanteDTO(
            "HUMANA",
            new PersonaHumanaRequestDTO(nombre, apellido, LocalDate.of(1990, 1, 1), Genero.FEMENINO),
            null,
            persona("DNI", documento, numero)
        );
    }

    private CrearDonanteDTO juridica(boolean representanteSinDireccion) {
        DireccionDto direccionRepresentante = representanteSinDireccion
            ? null
            : new DireccionDto("Suipacha", 20, "CABA", "Buenos Aires", "Argentina", null, "1000");
        return new CrearDonanteDTO(
            "JURIDICA",
            null,
            new PersonaJuridicaRequestDTO(
                "Empresa SA",
                List.of(new PersonaHumanaRequestDTO(
                    "Luis", "Gomez", LocalDate.of(1980, 5, 5), Genero.MASCULINO, direccionRepresentante
                )),
                "EMPRESA",
                "Alimentos"
            ),
            persona("CUIT", "30712345678", 100)
        );
    }

    private PersonaDto persona(String tipoDocumento, String documento, Integer numero) {
        return new PersonaDto(
            List.of(new ContactoDto("MAIL", "ana@mail.com", true)),
            new DireccionDto("Corrientes", numero, "CABA", "Buenos Aires", "Argentina", null, "1043"),
            new DocumentoDto(tipoDocumento, documento)
        );
    }

    private static final class RepositorioEnMemoria implements DonanteRepository {
        private final List<Donante> donantes = new ArrayList<>();

        @Override
        public Donante guardar(Donante donante) {
            if (donante.getId() == null) {
                asignarId(donante);
            }
            if (!donantes.contains(donante)) {
                donantes.add(donante);
            }
            return donante;
        }

        @Override
        public Optional<Donante> buscarPorId(UUID id) {
            return donantes.stream().filter(donante -> id.equals(donante.getId())).findFirst();
        }

        @Override
        public List<Donante> buscarTodos() {
            return List.copyOf(donantes);
        }

        @Override
        public List<Donante> buscarPagina(
                String texto,
                com.donaciones.serviciodonacionesydonantes.persona.models.TipoPersona tipo,
                Boolean bajas,
                com.donaciones.serviciodonacionesydonantes.donaciones.dto.OrdenListado orden,
                int pagina,
                int tamanio) {
            throw new UnsupportedOperationException("No se usa en estos tests");
        }

        @Override
        public long contar(String texto, com.donaciones.serviciodonacionesydonantes.persona.models.TipoPersona tipo,
                Boolean bajas) {
            throw new UnsupportedOperationException("No se usa en estos tests");
        }

        @Override
        public Optional<Donante> buscarPorDocumento(TipoDocumento tipo, String detalle) {
            return donantes.stream().filter(donante -> coincide(donante, tipo, detalle)).findFirst();
        }

        @Override
        public boolean existePorDocumento(TipoDocumento tipo, String detalle) {
            return donantes.stream().anyMatch(donante -> coincide(donante, tipo, detalle));
        }

        @Override
        public Optional<Donante> buscarPorEmail(String email) {
            return Optional.empty();
        }

        @Override
        public List<Donante> buscarInactivosSinNotificar(int dias) {
            return List.of();
        }

        @Override
        public Optional<PersonaHumana> buscarPersonaHumana(TipoDocumento tipo, String detalle) {
            return Optional.empty();
        }

        @Override
        public Optional<PersonaHumana> buscarPersonaHumanaPorNumeroDocumento(String detalle) {
            return Optional.empty();
        }

        int cantidad() {
            return donantes.size();
        }

        Donante unico() {
            return donantes.get(0);
        }

        private static boolean coincide(Donante donante, TipoDocumento tipo, String detalle) {
            return donante.getPersona().getDocumento().getTipo() == tipo
                && donante.getPersona().getDocumento().getDetalle().equals(detalle);
        }

        private static void asignarId(Donante donante) {
            try {
                Field id = Donante.class.getDeclaredField("id");
                id.setAccessible(true);
                id.set(donante, UUID.randomUUID());
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
