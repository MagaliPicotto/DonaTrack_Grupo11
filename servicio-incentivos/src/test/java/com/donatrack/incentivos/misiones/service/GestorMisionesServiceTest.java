package com.donatrack.incentivos.misiones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.ContactoDonante;
import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dto.EstadoMisionActualResponse;
import com.donatrack.incentivos.notificaciones.client.ClienteServicioNotificaciones;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;

class GestorMisionesServiceTest {

    private final List<String> notificacionesEnviadas = new ArrayList<>();
    private ClienteServicioDonaciones clienteDonaciones;
    private final ClienteServicioNotificaciones clienteServicioNotificaciones =
        (tipoContacto, detalleContacto, mensaje) ->
            notificacionesEnviadas.add(tipoContacto + ":" + detalleContacto + ":" + mensaje);

    @BeforeEach
    void setUp() {
        notificacionesEnviadas.clear();
        clienteDonaciones = new ClienteServicioDonaciones() {
            @Override
            public HistorialDonaciones obtenerDonacionesDonante(Long idDonante, LocalDate desde, LocalDate hasta) {
                return new HistorialDonaciones(List.of(
                    new DonacionResumen("Ropa", 5, LocalDate.of(2026, 1, 10), EstadoDonacion.ENTREGADA, 10L),
                    new DonacionResumen("Alimentos", 3, LocalDate.of(2026, 2, 10), EstadoDonacion.ENTREGADA, 11L)
                ));
            }

            @Override
            public ContactoDonante obtenerContactoPredeterminado(Long idDonante) {
                return new ContactoDonante("MAIL", "donante" + idDonante + "@test.com");
            }
        };
    }

    @Test
    void debeObtenerProgresoDeMisionActual() {
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService();
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        perfiles.crearPerfilIncentivo(9L, categoriaInicial, categoriaInicial.primeraMision());
        GestorMisionesService service = new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteDonaciones,
            clienteServicioNotificaciones
        );

        EstadoMisionActualResponse progreso = service.getEstadoMisionActual(9L);

        assertEquals("Primer gran aporte", progreso.descripcionMision());
        assertEquals(5, progreso.progresoActual());
        assertEquals(5, progreso.objetivo());
        assertEquals(true, progreso.completada());
    }

    @Test
    void debeActualizarMisionYCompletarSiCorresponde() {
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService();
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        perfiles.crearPerfilIncentivo(10L, categoriaInicial, categoriaInicial.primeraMision());
        GestorMisionesService service = new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteDonaciones,
            clienteServicioNotificaciones
        );

        EstadoMisionActualResponse progreso = service.actualizarEstadoMisionActual(10L);
        PerfilIncentivoDonante perfil = perfiles.getPerfilIncentivo(10L);

        assertEquals("Primer gran aporte", progreso.descripcionMision());
        assertEquals(true, progreso.completada());
        assertEquals(1, perfil.getMisionesCompletadas().size());
        assertEquals("Donante constante", perfil.getMisionActual().getDescripcion());
        assertEquals(List.of("Manos generosas"), perfiles.getInsignias(10L));
        assertEquals(
            List.of("MAIL:donante10@test.com:Completaste la mision Primer gran aporte y ganaste la insignia Manos generosas"),
            notificacionesEnviadas
        );
    }

    @Test
    void debeEnviarNotificacionCuandoCambiaDeCategoria() {
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService();
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        perfiles.crearPerfilIncentivo(12L, categoriaInicial, categoriaInicial.primeraMision());
        GestorMisionesService service = new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteDonaciones,
            clienteServicioNotificaciones
        );

        service.actualizarEstadoMisionActual(12L);
        service.actualizarEstadoMisionActual(12L);

        assertEquals(
            List.of(
                "MAIL:donante12@test.com:Completaste la mision Primer gran aporte y ganaste la insignia Manos generosas",
                "MAIL:donante12@test.com:Completaste la mision Donante constante y ganaste la insignia Constancia solidaria",
                "MAIL:donante12@test.com:Cambiaste a la categoria: SOSTENEDOR"
            ),
            notificacionesEnviadas
        );
    }

    @Test
    void noDebeCompletarMisionSiNoAlcanzaElObjetivo() {
        ClienteServicioDonaciones clienteSinProgreso = new ClienteServicioDonaciones() {
            @Override
            public HistorialDonaciones obtenerDonacionesDonante(Long idDonante, LocalDate desde, LocalDate hasta) {
                return new HistorialDonaciones(List.of(
                    new DonacionResumen("Ropa", 2, LocalDate.of(2026, 1, 10), EstadoDonacion.EN_DEPOSITO, 10L)
                ));
            }

            @Override
            public ContactoDonante obtenerContactoPredeterminado(Long idDonante) {
                return new ContactoDonante("MAIL", "donante" + idDonante + "@test.com");
            }
        };
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService();
        var categoriaInicial = catalogoMisiones.primeraCategoria();
        perfiles.crearPerfilIncentivo(11L, categoriaInicial, categoriaInicial.primeraMision());
        GestorMisionesService service = new GestorMisionesService(
            catalogoMisiones,
            perfiles,
            clienteSinProgreso,
            clienteServicioNotificaciones
        );

        EstadoMisionActualResponse progreso = service.actualizarEstadoMisionActual(11L);

        assertEquals(false, progreso.completada());
        assertEquals(0, perfiles.getPerfilIncentivo(11L).getMisionesCompletadas().size());
    }
}
