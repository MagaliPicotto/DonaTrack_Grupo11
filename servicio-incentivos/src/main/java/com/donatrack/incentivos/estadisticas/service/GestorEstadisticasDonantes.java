package com.donatrack.incentivos.estadisticas.service;

import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Locale;

import org.springframework.stereotype.Service;

import com.donatrack.incentivos.donaciones.client.ClienteServicioDonaciones;
import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;
import com.donatrack.incentivos.estadisticas.dto.AnaliticaDonanteResponse;
import com.donatrack.incentivos.estadisticas.dto.ComparacionResponse;
import com.donatrack.incentivos.estadisticas.dto.EvolucionPeriodoResponse;
import com.donatrack.incentivos.perfil.dominio.Documento;
import com.donatrack.incentivos.ranking.service.GestorRankingService;

@Service
public class GestorEstadisticasDonantes {

    private final ClienteServicioDonaciones clienteDonaciones;
    private final GestorRankingService gestorRankingService;

    public GestorEstadisticasDonantes(ClienteServicioDonaciones clienteDonaciones, GestorRankingService gestorRankingService) {
        this.clienteDonaciones = clienteDonaciones;
        this.gestorRankingService = gestorRankingService;
    }

    public AnaliticaDonanteResponse getEstadisticasDonante(Documento documento) {
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(documento, null, null);

        return new AnaliticaDonanteResponse(
            historial.obtenerTotalDonaciones(null, null),
            historial.obtenerTotalBienesDonados(null, null),
            historial.obtenerTotalOrganizacionesAyudadas(null, null),
            gestorRankingService.obtenerPosicionRankingActual(documento)
        );
    }

    public List<EvolucionPeriodoResponse> getEvolucion(
        Documento documento,
        LocalDate desde,
        LocalDate hasta,
        String agrupacion
    ) {
        validarRango(desde, hasta);
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(documento, desde, hasta);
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

    public ComparacionResponse getComparacion(
        Documento documento,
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
        HistorialDonaciones historial = clienteDonaciones.obtenerDonacionesPersona(documento, desdeConsulta, hastaConsulta);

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

