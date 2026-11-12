package com.donatrack.incentivos.estadisticas.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.DonacionResumen;
import com.donatrack.incentivos.donaciones.dominio.EstadoDonacion;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.estadisticas.dto.EstadisticasSistemaResponse;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.perfil.dominio.TipoDocumento;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class EstadisticasSistemaTest {

    private static final UUID ANA = new UUID(0, 1);
    private static final UUID EMPRESA = new UUID(0, 2);

    private final ClienteServicioDonaciones clienteDonaciones = new ClienteServicioDonaciones() {
        @Override
        public HistorialDonaciones obtenerDonacionesPersona(UUID idPersona, LocalDate desde, LocalDate hasta) {
            throw new UnsupportedOperationException();
        }

        @Override
        public HistorialDonaciones obtenerDonacionesSistema(LocalDate desde, LocalDate hasta) {
            return new HistorialDonaciones(List.of(
                donacion(3, LocalDate.of(2026, 1, 10), "10", ANA),
                donacion(2, LocalDate.of(2026, 1, 20), "11", EMPRESA),
                donacion(5, LocalDate.of(2026, 2, 5), "10", ANA)));
        }
    };

    private final GestorEstadisticasDonantes service = new GestorEstadisticasDonantes(clienteDonaciones, null);

    @Test
    void calculaTotalesYEvolucionMensualDeTodoElSistema() {
        EstadisticasSistemaResponse respuesta =
            service.getEstadisticasSistema(LocalDate.of(2026, 1, 1), LocalDate.of(2026, 2, 28), "mes");

        assertEquals(new EstadisticasSistemaResponse.Totales(3, 10, 2, 2), respuesta.totales());
        assertEquals(List.of(
            new EstadisticasSistemaResponse.PeriodoSistema("2026-01", 2, 5, 2, 2),
            new EstadisticasSistemaResponse.PeriodoSistema("2026-02", 1, 5, 1, 1)), respuesta.evolucion());
    }

    private static DonacionResumen donacion(int bienes, LocalDate fecha, String cuitEntidad, UUID idDonante) {
        return new DonacionResumen("Ropa", bienes, fecha, EstadoDonacion.ENTREGADA,
            new Documento(TipoDocumento.CUIT, cuitEntidad), idDonante);
    }
}
