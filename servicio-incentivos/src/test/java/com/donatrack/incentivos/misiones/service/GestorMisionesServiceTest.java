package com.donatrack.incentivos.misiones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.difusiones.client.ClienteServicioDifusiones;
import com.donatrack.incentivos.difusiones.dominio.EstadoPublicacionHito;
import com.donatrack.incentivos.difusiones.repository.PublicacionHitoRepositoryEnMemoria;
import com.donatrack.incentivos.difusiones.service.GestorDifusiones;
import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.ContactoDonante;
import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.donaciones.dominio.PersonaDonante;
import com.donatrack.incentivos.donaciones.dominio.TipoContacto;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisionesDePrueba;
import com.donatrack.incentivos.misiones.dominio.CategoriaDonante;
import com.donatrack.incentivos.misiones.dominio.Mision;
import com.donatrack.incentivos.misiones.dto.EstadoMisionActualResponse;
import com.donatrack.incentivos.notificaciones.client.ClienteServicioNotificaciones;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivo;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;
import com.donatrack.incentivos.perfil.repository.PerfilIncentivoRepositoryEnMemoria;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

class GestorMisionesServiceTest {

    private final ClienteServicioDonaciones clienteDonaciones = new ClienteServicioDonaciones() {
        @Override
        public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
            YearMonth mesAnterior = YearMonth.now().minusMonths(1);
            YearMonth mesActual = YearMonth.now();
            return new HistorialDonaciones(List.of(
                new DonacionResumen("Ropa", 5, mesAnterior.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
                new DonacionResumen("Alimentos", 3, mesActual.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "11"))
            ));
        }

        @Override
        public PersonaDonante obtenerPersona(UUID idPersona) {
            return new PersonaDonante(
                idPersona,
                "Juan",
                "Perez",
                null,
                List.of(
                    new ContactoDonante(TipoContacto.SMS, "111111", false),
                    new ContactoDonante(TipoContacto.MAIL, "juan@mail.com", true)
                )
            );
        }
    };
    private final List<String> notificacionesEnviadas = new ArrayList<>();
    private final ClienteServicioNotificaciones clienteServicioNotificaciones =
        (tipoContacto, detalleContacto, mensaje) -> notificacionesEnviadas.add(tipoContacto + ":" + detalleContacto + ":" + mensaje);
    private final List<UUID> publicacionesEnviadas = new ArrayList<>();
    private final ClienteServicioDifusiones clienteServicioDifusiones = publicacion -> {
        publicacionesEnviadas.add(publicacion.getId());
        publicacion.setEstado(EstadoPublicacionHito.ENVIADA_A_N8N);
        publicacion.setMensajeError(null);
    };
    private final GestorDifusiones gestorDifusiones = new GestorDifusiones(new PublicacionHitoRepositoryEnMemoria(), clienteDonaciones, clienteServicioDifusiones);

    @Test
    void debeObtenerProgresoDeMisionActual() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 9);
        perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());
        GestorMisionesService service = new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteDonaciones,
            clienteServicioNotificaciones,
            gestorDifusiones
        );

        EstadoMisionActualResponse progreso = service.getEstadoMisionActual(idPersona);

        assertEquals("Primer gran aporte", progreso.descripcionMision());
        assertEquals(5, progreso.progresoActual());
        assertEquals(5, progreso.objetivo());
        assertEquals(true, progreso.completada());
    }

    @Test
    void debeActualizarMisionYCompletarSiCorresponde() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 10);
        perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());
        GestorMisionesService service = new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteDonaciones,
            clienteServicioNotificaciones,
            gestorDifusiones
        );

        EstadoMisionActualResponse progreso = service.actualizarProgresoMisionActual(idPersona);
        PerfilIncentivo perfil = perfiles.getPerfilIncentivo(idPersona);

        assertEquals("Primer gran aporte", progreso.descripcionMision());
        assertEquals(true, progreso.completada());
        assertEquals(1, perfil.getMisionesCompletadas().size());
        assertEquals("Donante constante", perfil.getMisionActual().getMision().getDescripcion());
        assertEquals(List.of("Manos generosas"), perfiles.getInsignias(idPersona));
        assertEquals(
            List.of("MAIL:juan@mail.com:Completaste la mision Primer gran aporte y ganaste la insignia Manos generosas"),
            notificacionesEnviadas
        );
        assertEquals(1, publicacionesEnviadas.size());
        assertEquals("ENVIADA_A_N8N", gestorDifusiones.buscarPublicacion(publicacionesEnviadas.get(0)).getEstado().name());
    }

    @Test
    void debeEnviarNotificacionCuandoCambiaDeCategoria() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 12);
        perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());
        GestorMisionesService service = new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteDonaciones,
            clienteServicioNotificaciones,
            gestorDifusiones
        );

        service.actualizarProgresoMisionActual(idPersona);
        service.actualizarProgresoMisionActual(idPersona);

        assertEquals(
            List.of(
                "MAIL:juan@mail.com:Completaste la mision Primer gran aporte y ganaste la insignia Manos generosas",
                "MAIL:juan@mail.com:Completaste la mision Donante constante y ganaste la insignia Constancia solidaria",
                "MAIL:juan@mail.com:Cambiaste a la categoria: SOSTENEDOR"
            ),
            notificacionesEnviadas
        );
        assertEquals(2, publicacionesEnviadas.size());
    }

    @Test
    void noDebeCompletarMisionSiNoAlcanzaElObjetivo() {
        ClienteServicioDonaciones clienteSinProgreso = new ClienteServicioDonaciones() {
            @Override
            public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
                return new HistorialDonaciones(List.of(
                    new DonacionResumen("Ropa", 2, LocalDate.of(2026, 1, 10), EstadoDonacion.EN_DEPOSITO, new Documento(TipoDocumento.CUIT, "10"))
                ));
            }

            @Override
            public PersonaDonante obtenerPersona(UUID idPersona) {
                return new PersonaDonante(
                    idPersona,
                    "Juan",
                    "Perez",
                    null,
                    List.of(new ContactoDonante(TipoContacto.WHATSAPP, "12345678", true))
                );
            }
        };
        GestorDifusiones gestorDifusionesSinProgreso = new GestorDifusiones(new PublicacionHitoRepositoryEnMemoria(), clienteSinProgreso, clienteServicioDifusiones);
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 11);
        perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());
        GestorMisionesService service = new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteSinProgreso,
            clienteServicioNotificaciones,
            gestorDifusionesSinProgreso
        );

        EstadoMisionActualResponse progreso = service.actualizarProgresoMisionActual(idPersona);

        assertEquals(false, progreso.completada());
        assertEquals(0, perfiles.getPerfilIncentivo(idPersona).getMisionesCompletadas().size());
    }

    @Test
    void sinMisionActualDevuelveNulo() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        UUID idPersona = new UUID(0, 13);
        perfiles.crearPerfilIncentivo(idPersona, catalogoMisiones.primeraCategoria(), null);
        GestorMisionesService service = crearServicio(catalogoMisiones, perfiles, clienteDonaciones);

        EstadoMisionActualResponse progreso = service.actualizarProgresoMisionActual(idPersona);

        assertNull(progreso);
        assertNull(perfiles.getPerfilIncentivo(idPersona).getMisionActual());
    }

    @Test
    void progresoParcialGuardaPerfil() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 14);
        perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());
        HistorialDonaciones historial = new HistorialDonaciones(List.of(
            new DonacionResumen("Ropa", 3, LocalDate.of(2026, 1, 10), EstadoDonacion.EN_DEPOSITO, new Documento(TipoDocumento.CUIT, "10"))
        ));
        ClienteServicioDonaciones clienteConProgresoParcial = clienteConDatos(historial, new PersonaDonante(idPersona, "Juan", "Perez"));
        GestorMisionesService service = crearServicio(catalogoMisiones, perfiles, clienteConProgresoParcial);

        EstadoMisionActualResponse progreso = service.actualizarProgresoMisionActual(idPersona);

        assertEquals(3, progreso.progresoActual());
        assertEquals(false, progreso.completada());
        assertEquals(3, perfiles.getPerfilIncentivo(idPersona).getMisionActual().getProgreso());
    }

    @Test
    void misionesDisponiblesExcluyeCompletadas() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 15);
        PerfilIncentivo perfil = perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());
        perfil.completarMisionActual(LocalDateTime.now());
        perfil.asignarNuevaMision(categoriaInicial.siguienteMision(categoriaInicial.primeraMision()));
        GestorMisionesService service = crearServicio(catalogoMisiones, perfiles, clienteDonaciones);

        List<Mision> disponibles = service.getMisionesDisponibles(idPersona);

        assertEquals(List.of("Donante constante"), disponibles.stream().map(mision -> mision.getDescripcion()).toList());
    }

    @Test
    void sinContactoNoNotifica() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 16);
        perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.primeraMision());
        ClienteServicioDonaciones clienteSinContacto = clienteConDatos(
            new HistorialDonaciones(List.of(
                new DonacionResumen("Ropa", 5, LocalDate.of(2026, 1, 10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10"))
            )),
            new PersonaDonante(idPersona, "Juan", "Perez", null, List.of())
        );
        GestorMisionesService service = crearServicio(catalogoMisiones, perfiles, clienteSinContacto);

        EstadoMisionActualResponse progreso = service.actualizarProgresoMisionActual(idPersona);

        assertEquals(true, progreso.completada());
        assertEquals(1, perfiles.getPerfilIncentivo(idPersona).getMisionesCompletadas().size());
        assertEquals(List.of(), notificacionesEnviadas);
    }

    @Test
    void jobContinuaSiUnPerfilFalla() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idFallido = new UUID(0, 17);
        UUID idCorrecto = new UUID(0, 18);
        perfiles.crearPerfilIncentivo(idFallido, categoriaInicial, categoriaInicial.primeraMision());
        perfiles.crearPerfilIncentivo(idCorrecto, categoriaInicial, categoriaInicial.primeraMision());
        ClienteServicioDonaciones clienteConFalla = new ClienteServicioDonaciones() {
            @Override
            public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
                if (idFallido.equals(idPersona)) {
                    throw new IllegalStateException("Servicio de donaciones no disponible");
                }
                return new HistorialDonaciones(List.of(
                    new DonacionResumen("Ropa", 3, LocalDate.of(2026, 1, 10), EstadoDonacion.EN_DEPOSITO, new Documento(TipoDocumento.CUIT, "10"))
                ));
            }

            @Override
            public PersonaDonante obtenerPersona(UUID idPersona) {
                return new PersonaDonante(idPersona, "Juan", "Perez");
            }
        };
        GestorMisionesService service = crearServicio(catalogoMisiones, perfiles, clienteConFalla);

        service.actualizarProgresoMisionesPeriodico();

        assertEquals(3, perfiles.getPerfilIncentivo(idCorrecto).getMisionActual().getProgreso());
    }

    @Test
    void catalogoCompletoSinSiguienteMision() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        List<CategoriaDonante> categorias = catalogoMisiones.getCategoriasDonante();
        var ultimaCategoria = categorias.get(categorias.size() - 1);
        UUID idPersona = new UUID(0, 19);
        PerfilIncentivo perfil = perfiles.crearPerfilIncentivo(idPersona, ultimaCategoria, ultimaCategoria.primeraMision());
        perfil.completarMisionActual(LocalDateTime.now());
        perfil.asignarNuevaMision(ultimaCategoria.siguienteMision(ultimaCategoria.primeraMision()));
        HistorialDonaciones historial = new HistorialDonaciones(List.of(
            new DonacionResumen("Ropa", 1, LocalDate.of(2026, 1, 10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
            new DonacionResumen("Alimentos", 1, LocalDate.of(2026, 1, 11), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "11")),
            new DonacionResumen("Utiles", 1, LocalDate.of(2026, 1, 12), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "12")),
            new DonacionResumen("Ropa", 1, LocalDate.of(2026, 1, 13), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "13"))
        ));
        ClienteServicioDonaciones clienteConDonaciones = clienteConDatos(
            historial,
            new PersonaDonante(idPersona, "Juan", "Perez")
        );
        GestorMisionesService service = crearServicio(catalogoMisiones, perfiles, clienteConDonaciones);

        EstadoMisionActualResponse progreso = service.actualizarProgresoMisionActual(idPersona);

        assertEquals(true, progreso.completada());
        assertNull(perfiles.getPerfilIncentivo(idPersona).getMisionActual());
        assertEquals(2, perfiles.getPerfilIncentivo(idPersona).getMisionesCompletadas().size());
    }

    @Test
    void rachaCortadaSeNotificaUnaSolaVez() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 21);
        PerfilIncentivo perfil = perfiles.crearPerfilIncentivo(
            idPersona,
            categoriaInicial,
            categoriaInicial.getMisiones().get(1)
        );
        perfil.getMisionActual().setProgreso(2);
        YearMonth haceCuatroMeses = YearMonth.now().minusMonths(4);
        YearMonth haceTresMeses = YearMonth.now().minusMonths(3);
        ClienteServicioDonaciones cliente = clienteConDatos(
            new HistorialDonaciones(List.of(
                new DonacionResumen("Ropa", 1, haceCuatroMeses.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
                new DonacionResumen("Ropa", 1, haceTresMeses.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10"))
            )),
            new PersonaDonante(
                idPersona,
                "Ana",
                "Perez",
                null,
                List.of(new ContactoDonante(TipoContacto.MAIL, "ana@mail.com", true))
            )
        );
        GestorMisionesService service = crearServicio(catalogoMisiones, perfiles, cliente);

        service.actualizarProgresoMisionActual(idPersona);
        service.actualizarProgresoMisionActual(idPersona);

        assertEquals(1, notificacionesEnviadas.size());
        assertTrue(notificacionesEnviadas.get(0).contains("Se corto tu racha de la mision Donante constante"));
        assertEquals(0, perfiles.getPerfilIncentivo(idPersona).getMisionActual().getProgreso());
    }

    @Test
    void rachaQueYaEstabaEnCeroNoSeNotifica() {
        CatalogoMisiones catalogoMisiones = CatalogoMisionesDePrueba.crear();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(new PerfilIncentivoRepositoryEnMemoria());
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        UUID idPersona = new UUID(0, 22);
        perfiles.crearPerfilIncentivo(idPersona, categoriaInicial, categoriaInicial.getMisiones().get(1));
        YearMonth haceTresMeses = YearMonth.now().minusMonths(3);
        ClienteServicioDonaciones cliente = clienteConDatos(
            new HistorialDonaciones(List.of(
                new DonacionResumen("Ropa", 1, haceTresMeses.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10"))
            )),
            new PersonaDonante(
                idPersona,
                "Ana",
                "Perez",
                null,
                List.of(new ContactoDonante(TipoContacto.MAIL, "ana@mail.com", true))
            )
        );
        GestorMisionesService service = crearServicio(catalogoMisiones, perfiles, cliente);

        service.actualizarProgresoMisionActual(idPersona);

        assertEquals(List.of(), notificacionesEnviadas);
    }

    private GestorMisionesService crearServicio(
        CatalogoMisiones catalogoMisiones,
        GestorPerfilesIncentivoService perfiles,
        ClienteServicioDonaciones clienteDonaciones
    ) {
        GestorDifusiones difusiones = new GestorDifusiones(
            new PublicacionHitoRepositoryEnMemoria(),
            clienteDonaciones,
            clienteServicioDifusiones
        );
        return new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteDonaciones,
            clienteServicioNotificaciones,
            difusiones
        );
    }

    private ClienteServicioDonaciones clienteConDatos(HistorialDonaciones historial, PersonaDonante persona) {
        return new ClienteServicioDonaciones() {
            @Override
            public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
                return historial;
            }

            @Override
            public PersonaDonante obtenerPersona(UUID idPersona) {
                return persona;
            }
        };
    }
}
