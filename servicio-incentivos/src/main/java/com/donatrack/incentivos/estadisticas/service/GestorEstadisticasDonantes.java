package com.donatrack.incentivos.estadisticas.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.UUID;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.estadisticas.dto.AnaliticaDonanteResponse;
import com.donatrack.incentivos.estadisticas.dto.ComparacionResponse;
import com.donatrack.incentivos.estadisticas.dto.EstadisticasSistemaResponse;
import com.donatrack.incentivos.estadisticas.dto.EvolucionPeriodoResponse;
import com.donatrack.incentivos.ranking.service.GestorRanking;

@Service
public class GestorEstadisticasDonantes {

    private final ClienteServicioDonaciones clienteDonaciones;
    private final GestorRanking gestorRanking;

    public GestorEstadisticasDonantes(ClienteServicioDonaciones clienteDonaciones, GestorRanking gestorRanking) {
        this.clienteDonaciones = clienteDonaciones;
        this.gestorRanking = gestorRanking;
    }

    public AnaliticaDonanteResponse getEstadisticasDonante(UUID idPersona) {
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(idPersona, null, null);

        return new AnaliticaDonanteResponse(
            historial.obtenerTotalDonaciones(null, null),
            historial.obtenerTotalBienesDonados(null, null),
            historial.obtenerTotalOrganizacionesAyudadas(null, null),
            gestorRanking.obtenerPosicionRankingActual(idPersona)
        );
    }

    public List<EvolucionPeriodoResponse> getEvolucion(
        UUID idPersona,
        LocalDate desde,
        LocalDate hasta,
        String agrupacion
    ) {
        validarRango(desde, hasta);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(idPersona, desde, hasta);
        List<EvolucionPeriodoResponse> evolucion = new java.util.ArrayList<>();
        LocalDate cursor = desde;

        while (!cursor.isAfter(hasta)) {
            LocalDate inicioPeriodo = cursor;
            LocalDate finPeriodo = calcularFinPeriodo(cursor, hasta, agrupacion);
            String periodo = formatearPeriodo(inicioPeriodo, finPeriodo, agrupacion);

            evolucion.add(new EvolucionPeriodoResponse(
                periodo,
                historial.obtenerTotalDonaciones(inicioPeriodo, finPeriodo),
                historial.obtenerTotalBienesDonados(inicioPeriodo, finPeriodo),
                historial.obtenerTotalOrganizacionesAyudadas(inicioPeriodo, finPeriodo)
            ));
            cursor = finPeriodo.plusDays(1);
        }

        return evolucion;
    }

    /** Totales y evolución de todas las donaciones registradas entre desde y hasta (para administradores). */
    public EstadisticasSistemaResponse getEstadisticasSistema(LocalDate desde, LocalDate hasta, String agrupacion) {
        validarRango(desde, hasta);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesSistema(desde, hasta);
        List<EstadisticasSistemaResponse.PeriodoSistema> evolucion = new java.util.ArrayList<>();
        LocalDate cursor = desde;

        while (!cursor.isAfter(hasta)) {
            LocalDate inicioPeriodo = cursor;
            LocalDate finPeriodo = calcularFinPeriodo(cursor, hasta, agrupacion);

            evolucion.add(new EstadisticasSistemaResponse.PeriodoSistema(
                formatearPeriodo(inicioPeriodo, finPeriodo, agrupacion),
                historial.obtenerTotalDonaciones(inicioPeriodo, finPeriodo),
                historial.obtenerTotalBienesDonados(inicioPeriodo, finPeriodo),
                historial.obtenerTotalOrganizacionesAyudadas(inicioPeriodo, finPeriodo),
                historial.obtenerTotalDonantesActivos(inicioPeriodo, finPeriodo)
            ));
            cursor = finPeriodo.plusDays(1);
        }

        EstadisticasSistemaResponse.Totales totales = new EstadisticasSistemaResponse.Totales(
            historial.obtenerTotalDonaciones(desde, hasta),
            historial.obtenerTotalBienesDonados(desde, hasta),
            historial.obtenerTotalOrganizacionesAyudadas(desde, hasta),
            historial.obtenerTotalDonantesActivos(desde, hasta)
        );
        return new EstadisticasSistemaResponse(totales, evolucion);
    }

    public ComparacionResponse getComparacion(
        UUID idPersona,
        String mesBase,
        int anioBase,
        String mesComparacion,
        int anioComparacion
    ) {
        YearMonth base = YearMonth.of(anioBase, Integer.parseInt(mesBase));
        YearMonth comparacion = YearMonth.of(anioComparacion, Integer.parseInt(mesComparacion));
        LocalDate desdeMesBase = base.atDay(1);
        LocalDate hastaMesBase = base.atEndOfMonth();
        LocalDate desdeMesComparacion = comparacion.atDay(1);
        LocalDate hastaMesComparacion = comparacion.atEndOfMonth();
        LocalDate desdeConsulta = desdeMesBase.isBefore(desdeMesComparacion) ? desdeMesBase : desdeMesComparacion;
        LocalDate hastaConsulta = hastaMesBase.isAfter(hastaMesComparacion) ? hastaMesBase : hastaMesComparacion;
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(idPersona, desdeConsulta, hastaConsulta);

        int donacionesMesBase = historial.obtenerTotalDonaciones(desdeMesBase, hastaMesBase);
        int donacionesMesComparacion = historial.obtenerTotalDonaciones(desdeMesComparacion, hastaMesComparacion);
        int bienesMesBase = historial.obtenerTotalBienesDonados(desdeMesBase, hastaMesBase);
        int bienesMesComparacion = historial.obtenerTotalBienesDonados(desdeMesComparacion, hastaMesComparacion);
        int organizacionesAyudadasMesBase = historial.obtenerTotalOrganizacionesAyudadas(desdeMesBase, hastaMesBase);
        int organizacionesAyudadasMesComparacion = historial.obtenerTotalOrganizacionesAyudadas(desdeMesComparacion, hastaMesComparacion);

        return new ComparacionResponse(
            donacionesMesBase,
            donacionesMesComparacion,
            bienesMesBase,
            bienesMesComparacion,
            organizacionesAyudadasMesBase,
            organizacionesAyudadasMesComparacion
        );
    }

    private void validarRango(LocalDate desde, LocalDate hasta) {
        if (desde.isAfter(hasta)) {
            throw new IllegalArgumentException("La fecha 'desde' no puede ser posterior a 'hasta'.");
        }
    }

    private String formatearPeriodo(LocalDate inicioPeriodo, LocalDate finPeriodo, String agrupacion) {
        String agrupacionNormalizada = agrupacion == null ? "mes" : agrupacion.trim().toLowerCase(Locale.ROOT);

        return switch (agrupacionNormalizada) {
            case "dia" -> inicioPeriodo.toString();
            case "semana" -> inicioPeriodo + " al " + finPeriodo;
            case "mes" -> YearMonth.from(inicioPeriodo).toString();
            default -> throw new IllegalArgumentException("Agrupacion no soportada: " + agrupacion);
        };
    }

    private LocalDate calcularFinPeriodo(LocalDate fecha, LocalDate hasta, String agrupacion) {
        String agrupacionNormalizada = agrupacion == null ? "mes" : agrupacion.trim().toLowerCase(Locale.ROOT);

        return switch (agrupacionNormalizada) {
            case "dia" -> fecha;
            case "semana" -> {
                LocalDate finSemana = fecha.with(TemporalAdjusters.nextOrSame(java.time.DayOfWeek.SUNDAY));
                yield finSemana.isAfter(hasta) ? hasta : finSemana;
            }
            case "mes" -> {
                LocalDate finMes = fecha.with(TemporalAdjusters.lastDayOfMonth());
                yield finMes.isAfter(hasta) ? hasta : finMes;
            }
            default -> throw new IllegalArgumentException("Agrupacion no soportada: " + agrupacion);
        };
    }
}

