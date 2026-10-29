package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.categoria.models.UnidadMedida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionRepository;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.Genero;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoJuridico;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;

class GestorDonacionesTest {

    private final ClienteServicioIncentivos clienteServicioIncentivos = new ClienteServicioIncentivos() {
        @Override
        public void crearPerfilIncentivo(TipoDocumento tipoDocumento, String documento) {
        }

        @Override
        public void actualizarProgresoMision(TipoDocumento tipoDocumento, String documento) {
        }
    };

    private final AlmacenDonaciones almacen = new AlmacenDonaciones();
    private final GestorDonaciones gestor = new GestorDonaciones(
        clienteServicioIncentivos,
        almacen.donaciones(),
        almacen.segmentos()
    );

    @Test
    void agregarDonacion_guardaLaDonacionYSusSegmentos() {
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
    void obtenerDonacionesIndependientes_filtraPorDonanteYRangoDeFechas() {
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
    void buscarDonacionIndependiente_devuelveElSegmentoConElMismoId() {
        Donante donante = donanteHumano(1, "12345678");
        gestor.agregarDonacion(donacionConUnBien(donante));

        DonacionIndependiente guardada = gestor.obtenerDonacionesIndependientes(donante, null, null).get(0);
        DonacionIndependiente encontrada = gestor.buscarDonacionIndependiente(guardada);

        assertEquals(guardada.getId(), encontrada.getId());
        assertEquals(guardada, encontrada);
    }

    @Test
    void buscarDonacionIndependiente_siNoExisteLanzaExcepcion() {
        DonacionIndependiente inexistente = new DonacionIndependiente(
            UUID.randomUUID(),
            new ArrayList<>(),
            null,
            null,
            new ArrayList<>()
        );

        assertThrows(IllegalArgumentException.class, () -> gestor.buscarDonacionIndependiente(inexistente));
    }

    @Test
    void obtenerDonacionesIndependientesPersona_filtraPorDocumentoDePersonaHumana() {
        Donante donante = donanteHumano(1, "12345678");
        gestor.agregarDonacion(donacionConUnBien(donante));

        Documento documento = new Documento(TipoDocumento.DNI, "12345678");
        List<DonacionIndependiente> encontradas = gestor.obtenerDonacionesIndependientesPersona(
            documento,
            null,
            null
        );

        assertEquals(1, encontradas.size());
        assertTrue(gestor.obtenerDonacionesIndependientesPersona(
            new Documento(TipoDocumento.DNI, "999"),
            null,
            null
        ).isEmpty());
    }

    @Test
    void obtenerDonacionesIndependientesPersona_enPersonaJuridicaUsaElRepresentante() {
        PersonaHumana representante = personaHumana("40111222");
        PersonaJuridica empresa = new PersonaJuridica(
            new ArrayList<>(),
            null,
            new Documento(TipoDocumento.CUIT, "30712345678"),
            "Empresa SRL",
            List.of(representante),
            TipoJuridico.EMPRESA,
            "Alimentos"
        );
        Donante donante = new Donante(empresa, new UUID(0, 10));
        Donacion donacion = donacionConUnBien(donante);
        donacion.setRepresentante(representante);

        gestor.agregarDonacion(donacion);

        List<DonacionIndependiente> encontradas = gestor.obtenerDonacionesIndependientesPersona(
            new Documento(TipoDocumento.DNI, "40111222"),
            null,
            null
        );

        assertEquals(1, encontradas.size());
        assertTrue(gestor.obtenerDonacionesIndependientesPersona(
            new Documento(TipoDocumento.CUIT, "30712345678"),
            null,
            null
        ).isEmpty());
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
            public List<DonacionIndependiente> listarPorDonante(UUID idDonante, LocalDate fechaDesde, LocalDate fechaHasta) {
                return segmentos.stream()
                    .filter(segmento -> segmento.getDonacion() != null
                        && segmento.getDonacion().getDonante() != null
                        && idDonante.equals(segmento.getDonacion().getDonante().getId()))
                    .filter(segmento -> enRango(segmento.getFecha(), fechaDesde, fechaHasta))
                    .toList();
            }

            @Override
            public List<DonacionIndependiente> listarPorDocumento(Documento documento, LocalDate fechaDesde, LocalDate fechaHasta) {
                return segmentos.stream()
                    .filter(segmento -> coincideDocumento(segmento, documento))
                    .filter(segmento -> enRango(segmento.getFecha(), fechaDesde, fechaHasta))
                    .toList();
            }
        };

        DonacionRepository donaciones() {
            return donacionesRepo;
        }

        DonacionIndependienteRepository segmentos() {
            return segmentosRepo;
        }

        private static boolean coincideDocumento(DonacionIndependiente segmento, Documento documento) {
            if (documento == null || segmento.getDonacion() == null || segmento.getDonacion().getDonante() == null
                || segmento.getDonacion().getDonante().getPersona() == null
                || segmento.getDonacion().getDonante().getPersona().getDocumento() == null) {
                return false;
            }
            var persona = segmento.getDonacion().getDonante().getPersona();
            Documento comparado = persona instanceof PersonaJuridica
                ? segmento.getDonacion().getRepresentante() == null ? null : segmento.getDonacion().getRepresentante().getDocumento()
                : persona.getDocumento();
            return comparado != null
                && comparado.getTipo() == documento.getTipo()
                && comparado.getDetalle() != null
                && comparado.getDetalle().equalsIgnoreCase(documento.getDetalle());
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
