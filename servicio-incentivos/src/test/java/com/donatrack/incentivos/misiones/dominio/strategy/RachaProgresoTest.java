package com.donatrack.incentivos.misiones.dominio.strategy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.misiones.dominio.Insignia;
import com.donatrack.incentivos.misiones.dominio.MisionAsignada;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;

class RachaProgresoTest {

    @Test
    void unaRachaVieja_sePierdeSiHaceMasDeUnMesQueNoSeDona() {
        Racha racha = new Racha("Donante constante", new Insignia("Constancia solidaria"), 2);
        MisionAsignada misionAsignada = new MisionAsignada(racha, 0, null);

        HistorialDonaciones historialViejo = new HistorialDonaciones(List.of(
            new DonacionResumen("Ropa", 5, LocalDate.of(2026, 1, 10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
            new DonacionResumen("Ropa", 5, LocalDate.of(2026, 2, 10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10"))
        ));

        int progreso = misionAsignada.medirProgreso(historialViejo);

        assertEquals(0, progreso);
        assertTrue(misionAsignada.verificarPerdidaProgreso());
    }

    @Test
    void unaRachaVigente_noSePierdeSiElUltimoMesConDonacionEsElActual() {
        Racha racha = new Racha("Donante constante", new Insignia("Constancia solidaria"), 2);
        MisionAsignada misionAsignada = new MisionAsignada(racha, 0, null);

        YearMonth mesActual = YearMonth.now();
        YearMonth mesAnterior = mesActual.minusMonths(1);

        HistorialDonaciones historialVigente = new HistorialDonaciones(List.of(
            new DonacionResumen("Ropa", 5, mesAnterior.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
            new DonacionResumen("Ropa", 5, mesActual.atDay(5), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10"))
        ));

        int progreso = misionAsignada.medirProgreso(historialVigente);

        assertEquals(2, progreso);
        assertFalse(misionAsignada.verificarPerdidaProgreso());
    }

    @Test
    void unaRachaVigente_noSePierdeSiTodaviaNoDonoEsteMesPeroSiElAnterior() {
        Racha racha = new Racha("Donante constante", new Insignia("Constancia solidaria"), 2);
        MisionAsignada misionAsignada = new MisionAsignada(racha, 0, null);

        YearMonth mesAnterior = YearMonth.now().minusMonths(1);
        YearMonth dosMesesAtras = mesAnterior.minusMonths(1);

        HistorialDonaciones historialVigente = new HistorialDonaciones(List.of(
            new DonacionResumen("Ropa", 5, dosMesesAtras.atDay(10), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10")),
            new DonacionResumen("Ropa", 5, mesAnterior.atDay(5), EstadoDonacion.ENTREGADA, new Documento(TipoDocumento.CUIT, "10"))
        ));

        int progreso = misionAsignada.medirProgreso(historialVigente);

        assertEquals(2, progreso);
        assertFalse(misionAsignada.verificarPerdidaProgreso());
    }

    @Test
    void unaRachaCortada_armaElMensajeDeAviso() {
        Racha racha = new Racha("Donante constante", new Insignia("Constancia solidaria"), 2);

        assertEquals(
            List.of("Se corto tu racha de la mision Donante constante"),
            racha.mensajesPorCambioDeProgreso(2, 0)
        );
        assertEquals(List.of(), racha.mensajesPorCambioDeProgreso(0, 0));
        assertEquals(List.of(), racha.mensajesPorCambioDeProgreso(3, 1));
    }
}
