package com.donatrack.incentivos.misiones.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.estadisticas.dominio.DonacionResumen;
import com.donatrack.incentivos.estadisticas.dominio.EstadoDonacion;
import com.donatrack.incentivos.estadisticas.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.CatalogoMisiones;
import com.donatrack.incentivos.misiones.dominio.EstadoMisionActual;
import com.donatrack.incentivos.perfil.dominio.PerfilIncentivoDonante;
import com.donatrack.incentivos.perfil.service.GestorPerfilesIncentivoService;
import com.donatrack.incentivos.shared.client.ClienteDonaciones;

class GestorMisionesServiceTest {

    private final ClienteDonaciones clienteDonaciones = (idDonante, desde, hasta) -> new HistorialDonaciones(List.of(
        new DonacionResumen("Ropa", 5, LocalDate.of(2026, 1, 10), EstadoDonacion.ENTREGADA, 10L),
        new DonacionResumen("Alimentos", 3, LocalDate.of(2026, 2, 10), EstadoDonacion.ENTREGADA, 11L)
    ));

    @Test
    void debeObtenerProgresoDeMisionActual() {
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(catalogoMisiones);
        perfiles.crearPerfilIncentivo(9L);
        GestorMisionesService service = new GestorMisionesService(catalogoMisiones, perfiles, clienteDonaciones);

        EstadoMisionActual progreso = service.getEstadoMisionActual(9L);

        assertEquals("Primer gran aporte", progreso.getMision().getDescripcion());
        assertEquals(5, progreso.getProgresoActual());
        assertEquals(5, progreso.getObjetivo());
        assertEquals(true, progreso.isCompletada());
    }

    @Test
    void debeActualizarMisionYCompletarSiCorresponde() {
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(catalogoMisiones);
        perfiles.crearPerfilIncentivo(10L);
        GestorMisionesService service = new GestorMisionesService(catalogoMisiones, perfiles, clienteDonaciones);

        EstadoMisionActual progreso = service.actualizarEstadoMisionActual(10L);
        PerfilIncentivoDonante perfil = perfiles.getPerfilIncentivo(10L);

        assertEquals("Primer gran aporte", progreso.getMision().getDescripcion());
        assertEquals(true, progreso.isCompletada());
        assertEquals(1, perfil.getMisionesCompletadas().size());
        assertEquals("Donante constante", perfil.getMisionActual().getDescripcion());
        assertEquals(List.of("Manos generosas"), perfiles.getInsignias(10L));
    }

    @Test
    void noDebeCompletarMisionSiNoAlcanzaElObjetivo() {
        ClienteDonaciones clienteSinProgreso = (idDonante, desde, hasta) -> new HistorialDonaciones(List.of(
            new DonacionResumen("Ropa", 2, LocalDate.of(2026, 1, 10), EstadoDonacion.EN_DEPOSITO, 10L)
        ));
        CatalogoMisiones catalogoMisiones = new CatalogoMisiones();
        GestorPerfilesIncentivoService perfiles = new GestorPerfilesIncentivoService(catalogoMisiones);
        perfiles.crearPerfilIncentivo(11L);
        GestorMisionesService service = new GestorMisionesService(catalogoMisiones, perfiles, clienteSinProgreso);

        EstadoMisionActual progreso = service.actualizarEstadoMisionActual(11L);

        assertEquals(false, progreso.isCompletada());
        assertEquals(0, perfiles.getPerfilIncentivo(11L).getMisionesCompletadas().size());
    }
}
