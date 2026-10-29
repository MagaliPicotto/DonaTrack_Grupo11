package com.donatrack.incentivos.misiones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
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
}
