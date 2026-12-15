package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.AvisadorAsignacion;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Asignado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnTraslado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Entregado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.ListoParaEntregar;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionRepository;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.Contacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoContacto;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;

class GestorDonacionesTest {

    private final ClienteServicioIncentivos clienteServicioIncentivos = new ClienteServicioIncentivos() {
        @Override
        public void crearPerfilIncentivo(UUID idPersona) {
        }

        @Override
        public void actualizarProgresoMision(UUID idPersona) {
        }

        @Override
        public void darDeBajaPerfil(UUID idPersona) {
        }
    };

    private final AlmacenDonaciones almacen = new AlmacenDonaciones();
    private final NotificacionClient notificaciones = mock(NotificacionClient.class);
    private final AvisadorAsignacion avisadorAsignacion = mock(AvisadorAsignacion.class);
    private final GestorDonaciones gestor = new GestorDonaciones(
        clienteServicioIncentivos,
        almacen.donaciones(),
        almacen.segmentos(),
        notificaciones,
        avisadorAsignacion
    );

    @Test
    void agregarDonacion_guardaSegmentoYActualizaDonante() {
        Donante donante = donanteHumano(1, "12345678");
        Donacion donacion = donacionConUnBien(donante);

        gestor.agregarDonacion(donacion);

        List<DonacionIndependiente> segmentos = gestor.obtenerDonacionesIndependientes(donante, null, null);

        assertEquals(1, segmentos.size());
        assertEquals(donacion, segmentos.get(0).getDonacion());
        assertEquals(LocalDate.now(), donante.getUltimaInteraccion());
        assertFalse(donante.isNotificadoPorInactividad());
    }

    @Test
    void agregarDonacion_unidadUno_guarda() {
        Donante donante = donanteHumano(1, "12345678");
        Donacion donacion = new Donacion(
            donante, null, "una unidad",
            List.of(new BienPerecedero(new Subcategoria("Alimentos", UnidadMedida.UNIDAD), "Arroz", 1f, null, LocalDate.of(2026, 12, 31))),
            new ArrayList<>()
        );

        gestor.agregarDonacion(donacion);

        assertEquals(1, donacion.getSegmentaciones().size());
        assertEquals(1f, donacion.getSegmentaciones().get(0).cantidadTotal());
    }

    @Test
    void agregarDonacion_litroConFraccion_guarda() {
        Donante donante = donanteHumano(1, "12345678");
        Donacion donacion = new Donacion(
            donante, null, "medio litro",
            List.of(new BienPerecedero(new Subcategoria("Bebidas", UnidadMedida.LITRO), "Leche", 0.5f, null, LocalDate.of(2026, 12, 31))),
            new ArrayList<>()
        );

        gestor.agregarDonacion(donacion);

        assertEquals(1, gestor.obtenerDonacionesIndependientes(donante, null, null).size());
    }

    @Test
    void agregarDonacion_cantidadInvalida_noGuarda() {
        Donante donante = donanteHumano(1, "12345678");
        Subcategoria unidad = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);

        assertThrows(IllegalArgumentException.class, () -> bien(unidad, 0f));
        assertThrows(IllegalArgumentException.class, () -> bien(unidad, -1f));
        assertThrows(IllegalArgumentException.class, () -> bien(unidad, 0.5f));
        assertTrue(gestor.obtenerDonacionesIndependientes(donante, null, null).isEmpty());
    }

    @Test
    void agregarDonacion_sinBienes_quedaSinSegmentos() {
        Donante donante = donanteHumano(1, "12345678");
        Donacion donacion = new Donacion(donante, null, "vacia", new ArrayList<>(), new ArrayList<>());

        gestor.agregarDonacion(donacion);

        assertTrue(donacion.getSegmentaciones().isEmpty());
        assertTrue(gestor.obtenerDonacionesIndependientes(donante, null, null).isEmpty());
    }

    @Test
    void agregarDonacion_mismaSubcategoriaYVencimiento_unSegmento() {
        Donante donante = donanteHumano(1, "12345678");
        Subcategoria alimentos = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);
        LocalDate vencimiento = LocalDate.of(2026, 12, 31);
        Donacion donacion = new Donacion(
            donante, null, "dos iguales",
            List.of(
                new BienPerecedero(alimentos, "Arroz", 1f, null, vencimiento),
                new BienPerecedero(alimentos, "Fideos", 2f, null, vencimiento)
            ),
            new ArrayList<>()
        );

        gestor.agregarDonacion(donacion);

        assertEquals(1, donacion.getSegmentaciones().size());
        assertEquals(2, donacion.getSegmentaciones().get(0).getBienes().size());
    }

    @Test
    void agregarDonacion_mismoNombreYOtroVencimiento_dosSegmentos() {
        Donante donante = donanteHumano(1, "12345678");
        Subcategoria alimentos = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);
        Donacion donacion = new Donacion(
            donante, null, "dos fechas",
            List.of(
                new BienPerecedero(alimentos, "Arroz", 1f, null, LocalDate.of(2026, 12, 31)),
                new BienPerecedero(alimentos, "Fideos", 2f, null, LocalDate.of(2026, 6, 1))
            ),
            new ArrayList<>()
        );

        gestor.agregarDonacion(donacion);

        assertEquals(2, donacion.getSegmentaciones().size());
    }

    @Test
    void listar_filtraPorDonanteYFechas() {
        Donante donante = donanteHumano(1, "111");
        Donante otroDonante = donanteHumano(2, "222");

        gestor.agregarDonacion(donacionConUnBien(donante));
        gestor.agregarDonacion(donacionConUnBien(otroDonante));

        DonacionIndependiente delDonante = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);
        delDonante.getDonacion().setFecha(LocalDate.of(2026, 8, 10));

        List<DonacionIndependiente> enRango = gestor.obtenerDonacionesIndependientes(
            donante,
            LocalDate.of(2026, 8, 1),
            LocalDate.of(2026, 8, 31)
        );
        List<DonacionIndependiente> fueraDeRango = gestor.obtenerDonacionesIndependientes(
            donante,
            LocalDate.of(2026, 1, 1),
            LocalDate.of(2026, 1, 31)
        );

        assertEquals(1, enRango.size());
        assertTrue(fueraDeRango.isEmpty());
    }

    @Test
    void buscar_mismoId_devuelveElSegmento() {
        Donante donante = donanteHumano(1, "12345678");
        gestor.agregarDonacion(donacionConUnBien(donante));

        DonacionIndependiente guardada = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);
        DonacionIndependiente encontrada = gestor.buscarDonacionIndependiente(guardada);

        assertEquals(guardada.getId(), encontrada.getId());
        assertEquals(guardada, encontrada);
    }

    @Test
    void buscar_inexistente_lanza() {
        DonacionIndependiente inexistente = new DonacionIndependiente(
            UUID.randomUUID(),
            new ArrayList<>(),
            null
        );

        assertThrows(NoEncontradoException.class, () -> gestor.buscarDonacionIndependiente(inexistente));
    }

    @Test
    void confirmarEntrega_enTraslado_quedaEntregadaYAvisa() {
        Contacto contacto = new Contacto(TipoContacto.MAIL, "ana@mail.com", true);
        DonacionIndependiente donacion = donacionEnTraslado(contacto);

        gestor.confirmarEntrega(List.of(donacion.getId()), "AB123CD");

        assertInstanceOf(Entregado.class, donacion.estadoActual());
        verify(notificaciones).enviarNotificacion(eq(contacto), argThat(mensaje -> mensaje.contains("AB123CD")));
        verify(avisadorAsignacion).alEntregar(eq(donacion.getId()), argThat(comprobante -> comprobante.contains("AB123CD")));
    }

    @Test
    void entregaFallida_enTraslado_quedaFallidaHastaLaRevisionYAvisa() {
        Contacto contacto = new Contacto(TipoContacto.MAIL, "ana@mail.com", true);
        DonacionIndependiente donacion = donacionEnTraslado(contacto);

        gestor.marcarEntregaFallida(List.of(donacion.getId()), "cerrado");

        assertInstanceOf(EntregaFallida.class, donacion.estadoActual());
        verify(notificaciones).enviarNotificacion(eq(contacto), argThat(mensaje -> mensaje.contains("cerrado")));
        verify(avisadorAsignacion).alFallarEntrega(donacion.getId(), "cerrado");
    }

    @Test
    void devolverAlDeposito_entregaFallida_vuelveAAsignado() {
        DonacionIndependiente donacion = donacionEnTraslado(new Contacto(TipoContacto.MAIL, "ana@mail.com", true));
        gestor.marcarEntregaFallida(List.of(donacion.getId()), "cerrado");

        List<UUID> devueltas = gestor.devolverAlDeposito(List.of(donacion.getId()));

        assertEquals(List.of(donacion.getId()), devueltas);
        assertInstanceOf(Asignado.class, donacion.estadoActual());
    }

    @Test
    void devolverAlDeposito_sinEntregaFallida_noCambia() {
        DonacionIndependiente donacion = donacionEnTraslado(new Contacto(TipoContacto.MAIL, "ana@mail.com", true));

        List<UUID> devueltas = gestor.devolverAlDeposito(List.of(donacion.getId()));

        assertTrue(devueltas.isEmpty());
        assertInstanceOf(EnTraslado.class, donacion.estadoActual());
    }

    @Test
    void confirmarEntrega_fueraDeTraslado_noCambiaNiAvisa() {
        Donante donante = donanteHumano(1, "12345678");
        gestor.agregarDonacion(donacionConUnBien(donante));
        DonacionIndependiente donacion = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);

        gestor.confirmarEntrega(List.of(donacion.getId()), "AB123CD");

        assertInstanceOf(EnDeposito.class, donacion.estadoActual());
        verifyNoInteractions(notificaciones);
        verifyNoInteractions(avisadorAsignacion);
    }

    @Test
    void entregaFallida_fueraDeTraslado_noCambiaNiAvisa() {
        Donante donante = donanteHumano(1, "12345678");
        gestor.agregarDonacion(donacionConUnBien(donante));
        DonacionIndependiente donacion = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);

        gestor.marcarEntregaFallida(List.of(donacion.getId()), "cerrado");

        assertInstanceOf(EnDeposito.class, donacion.estadoActual());
        verifyNoInteractions(notificaciones);
        verifyNoInteractions(avisadorAsignacion);
    }

    @Test
    void darDeBajaDonacion_todaEnDeposito_quedaConFechaDeBaja() {
        Donacion donacion = donacionConUnBien(donanteHumano(1, "12345678"));
        gestor.agregarDonacion(donacion);

        gestor.darDeBajaDonacion(donacion.getId());

        assertTrue(donacion.estaDadaDeBaja());
        assertThrows(ConflictoException.class, () -> gestor.darDeBajaDonacion(donacion.getId()));
    }

    @Test
    void darDeBajaDonacion_conUnaParteFueraDelDeposito_conflicto() {
        DonacionIndependiente enTraslado = donacionEnTraslado(new Contacto(TipoContacto.MAIL, "ana@mail.com", true));
        UUID idDonacion = enTraslado.getDonacion().getId();

        assertThrows(ConflictoException.class, () -> gestor.darDeBajaDonacion(idDonacion));
        assertFalse(enTraslado.getDonacion().estaDadaDeBaja());
    }

    @Test
    void modificarDescripcion_cambiaLaDescripcionSalvoQueEsteDadaDeBaja() {
        Donacion donacion = donacionConUnBien(donanteHumano(1, "12345678"));
        gestor.agregarDonacion(donacion);

        gestor.modificarDescripcion(donacion.getId(), "Nueva descripción");
        assertEquals("Nueva descripción", donacion.getDescripcion());

        gestor.darDeBajaDonacion(donacion.getId());
        assertThrows(ConflictoException.class, () -> gestor.modificarDescripcion(donacion.getId(), "Otra"));
    }

    @Test
    void iniciarTraslado_asignadaOLista_quedaEnTraslado() {
        Donante donante = donanteHumano(7, "77777777");
        gestor.agregarDonacion(donacionConUnBien(donante));
        gestor.agregarDonacion(donacionConUnBien(donante));
        List<DonacionIndependiente> segmentos = gestor.obtenerDonacionesIndependientes(donante, null, null);
        DonacionIndependiente asignada = segmentos.get(0);
        DonacionIndependiente lista = segmentos.get(1);
        ((EnDeposito) asignada.estadoActual()).asignar(asignada);
        ((EnDeposito) lista.estadoActual()).asignar(lista);
        ((Asignado) lista.estadoActual()).planificarRuta(lista);

        gestor.iniciarTraslado(List.of(asignada.getId(), lista.getId()));

        assertInstanceOf(EnTraslado.class, asignada.estadoActual());
        assertInstanceOf(EnTraslado.class, lista.estadoActual());
    }

    @Test
    void iniciarTraslado_enDeposito_noCambia() {
        Donante donante = donanteHumano(8, "88888888");
        gestor.agregarDonacion(donacionConUnBien(donante));
        DonacionIndependiente enDeposito = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);

        gestor.iniciarTraslado(List.of(enDeposito.getId()));

        assertInstanceOf(EnDeposito.class, enDeposito.estadoActual());
    }

    private DonacionIndependiente donacionEnTraslado(Contacto contacto) {
        PersonaHumana persona = personaHumana("12345678");
        persona.agregarContacto(contacto);
        Donante donante = new Donante(persona, new UUID(0, 1));
        gestor.agregarDonacion(donacionConUnBien(donante));

        DonacionIndependiente donacion = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);
        ((EnDeposito) donacion.estadoActual()).asignar(donacion);
        ((Asignado) donacion.estadoActual()).planificarRuta(donacion);
        ((ListoParaEntregar) donacion.estadoActual()).iniciarTraslado(donacion);
        return donacion;
    }

    private Donante donanteHumano(int id, String numeroDocumento) {
        return new Donante(personaHumana(numeroDocumento), new UUID(0, id));
    }

    private PersonaHumana personaHumana(String numeroDocumento) {
        return new PersonaHumana(
            new ArrayList<>(),
            null,
            new Documento(TipoDocumento.DNI, numeroDocumento),
            "Ana",
            "Perez",
            LocalDate.of(1990, 1, 1),
            Genero.FEMENINO
        );
    }

    private BienPerecedero bien(Subcategoria subcategoria, float cantidad) {
        return new BienPerecedero(subcategoria, "Arroz", cantidad, null, LocalDate.of(2026, 12, 31));
    }

    private Donacion donacionConUnBien(Donante donante) {
        Subcategoria subcategoria = new Subcategoria("Alimentos", UnidadMedida.UNIDAD);

        return new Donacion(
            donante,
            null,
            "Donacion de prueba",
            List.of(new BienPerecedero(
                subcategoria,
                "Arroz",
                10f,
                null,
                LocalDate.of(2026, 12, 31)
            )),
            new ArrayList<>()
        );
    }

    /** Doble de los repositorios: guarda en memoria y aplica los mismos filtros que la consulta. */
    private static final class AlmacenDonaciones {
        private final List<Donacion> donaciones = new ArrayList<>();
        private final List<DonacionIndependiente> segmentos = new ArrayList<>();
        private final DonacionRepository donacionesRepo = new DonacionRepository() {
            @Override
            public Donacion guardar(Donacion donacion) {
                asignarId(donacion);
                if (!donaciones.contains(donacion)) {
                    donaciones.add(donacion);
                }
                for (DonacionIndependiente segmento : donacion.getSegmentaciones()) {
                    segmentosRepo.guardar(segmento);
                }
                return donacion;
            }

            @Override
            public Optional<Donacion> buscarPorId(UUID id) {
                return donaciones.stream().filter(donacion -> donacion.getId().equals(id)).findFirst();
            }

            @Override
            public boolean existePorDonante(UUID idDonante) {
                return donaciones.stream().anyMatch(donacion -> donacion.getDonante() != null
                    && idDonante.equals(donacion.getDonante().getId()));
            }

            @Override
            public void darDeBaja(UUID idDonacion, LocalDate fecha) {
                buscarPorId(idDonacion).ifPresent(donacion -> donacion.darDeBaja(fecha));
            }

            @Override
            public void actualizarDescripcion(UUID idDonacion, String descripcion) {
                buscarPorId(idDonacion).ifPresent(donacion -> donacion.setDescripcion(descripcion));
            }
        };
        private final DonacionIndependienteRepository segmentosRepo = new DonacionIndependienteRepository() {
            @Override
            public DonacionIndependiente guardar(DonacionIndependiente segmento) {
                asignarId(segmento);
                if (!segmentos.contains(segmento)) {
                    segmentos.add(segmento);
                }
                return segmento;
            }

            @Override
            public Optional<DonacionIndependiente> buscarPorId(UUID id) {
                return segmentos.stream().filter(segmento -> segmento.getId().equals(id)).findFirst();
            }

            @Override
            public List<DonacionIndependiente> buscarTodas() {
                return List.copyOf(segmentos);
            }

            @Override
            public List<DonacionIndependiente> listarPorDonante(
                UUID idDonante,
                LocalDate fechaDesde,
                LocalDate fechaHasta,
                com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion estado,
                String categoria,
                String subcategoria
            ) {
                return segmentos.stream()
                    .filter(segmento -> segmento.getDonacion() != null
                        && segmento.getDonacion().getDonante() != null
                        && idDonante.equals(segmento.getDonacion().getDonante().getId()))
                    .filter(segmento -> enRango(segmento.getFecha(), fechaDesde, fechaHasta))
                    .filter(segmento -> estado == null || estado == segmento.getTipoEstadoDonacion())
                    .filter(segmento -> categoria == null
                        || categoria.equals(segmento.getSubcategoria().getCategoria()))
                    .filter(segmento -> subcategoria == null
                        || subcategoria.equals(segmento.getSubcategoria().getNombre()))
                    .toList();
            }

            @Override
            public List<DonacionIndependiente> listar(
                com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones filtro
            ) {
                throw new UnsupportedOperationException("No se usa en estos tests");
            }

            @Override
            public List<DonacionIndependiente> buscar(
                com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones filtro,
                int pagina,
                int tamanio
            ) {
                throw new UnsupportedOperationException("No se usa en estos tests");
            }

            @Override
            public long contar(com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones filtro) {
                throw new UnsupportedOperationException("No se usa en estos tests");
            }

            @Override
            public void actualizarEstado(com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion estado) {
                throw new UnsupportedOperationException("No se usa en estos tests");
            }

            @Override
            public List<com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion> historial(UUID idDonacion) {
                throw new UnsupportedOperationException("No se usa en estos tests");
            }

            @Override
            public java.util.Map<UUID, List<com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion>> historiales(
                    java.util.Collection<UUID> idsDonaciones) {
                throw new UnsupportedOperationException("No se usa en estos tests");
            }
        };

        DonacionRepository donaciones() {
            return donacionesRepo;
        }

        DonacionIndependienteRepository segmentos() {
            return segmentosRepo;
        }

        private static boolean enRango(LocalDate fecha, LocalDate desde, LocalDate hasta) {
            if (desde == null && hasta == null) {
                return true;
            }
            if (fecha == null) {
                return false;
            }
            return (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta));
        }

        private static void asignarId(Object entidad) {
            try {
                Field id = entidad.getClass().getDeclaredField("id");
                id.setAccessible(true);
                if (id.get(entidad) == null) {
                    id.set(entidad, UUID.randomUUID());
                }
            } catch (ReflectiveOperationException e) {
                throw new IllegalStateException(e);
            }
        }
    }
}
