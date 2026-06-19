package com.donatrack.incentivos.estadisticas.dominio;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Objects;

public class HistorialDonaciones {

    private List<DonacionResumen> donaciones;

    public HistorialDonaciones(List<DonacionResumen> donaciones) {
        this.donaciones = List.copyOf(donaciones);
    }

    public List<DonacionResumen> getDonaciones() {
        return donaciones;
    }

    public void setDonaciones(List<DonacionResumen> donaciones) {
        this.donaciones = List.copyOf(donaciones);
    }

    public boolean tieneRachaDeMeses(int cantidadMeses) {
        if (cantidadMeses <= 0 || donaciones.isEmpty()) {
            return false;
        }

        List<YearMonth> mesesConDonaciones = donaciones.stream()
            .map(donacion -> YearMonth.from(donacion.getFechaDonacion()))
            .distinct()
            .sorted()
            .toList();

        int rachaActual = 1;
        for (int i = 1; i < mesesConDonaciones.size(); i++) {
            YearMonth mesAnterior = mesesConDonaciones.get(i - 1);
            YearMonth mesActual = mesesConDonaciones.get(i);

            if (mesAnterior.plusMonths(1).equals(mesActual)) {
                rachaActual++;
                if (rachaActual >= cantidadMeses) {
                    return true;
                }
            } else {
                rachaActual = 1;
            }
        }

        return rachaActual >= cantidadMeses;
    }

    public boolean donacionConBienes(int cantidadBienes) {
        return donaciones.stream().anyMatch(donacion -> donacion.getCantidadBienes() >= cantidadBienes);
    }

    public int obtenerUltimaRachaMeses() {
        if (donaciones.isEmpty()) {
            return 0;
        }

        List<YearMonth> mesesConDonaciones = donaciones.stream()
            .map(donacion -> YearMonth.from(donacion.getFechaDonacion()))
            .distinct()
            .sorted()
            .toList();

        int ultimaRacha = 1;

        for (int i = mesesConDonaciones.size() - 1; i > 0; i--) {
            YearMonth mesActual = mesesConDonaciones.get(i);
            YearMonth mesAnterior = mesesConDonaciones.get(i - 1);

            if (mesAnterior.plusMonths(1).equals(mesActual)) {
                ultimaRacha++;
            } else {
                break;
            }
        }

        return ultimaRacha;
    }

    public int obtenerMaximaCantidadBienesEnUnaDonacion() {
        return donaciones.stream()
            .mapToInt(DonacionResumen::getCantidadBienes)
            .max()
            .orElse(0);
    }

    public int categoriasDistintas() {
        return (int) donaciones.stream()
            .map(DonacionResumen::getCategoria)
            .filter(Objects::nonNull)
            .distinct()
            .count();
    }

    public long donacionesEntregadas() {
        return donaciones.stream()
            .filter(donacion -> EstadoDonacion.ENTREGADA.equals(donacion.getEstadoDonacion()))
            .count();
    }

    public int obtenerTotalDonaciones(LocalDate desde, LocalDate hasta) {
        return obtenerDonacionesParaCalculo(desde, hasta).size();
    }

    public int obtenerTotalBienesDonados(LocalDate desde, LocalDate hasta) {
        return obtenerDonacionesParaCalculo(desde, hasta).stream()
            .mapToInt(DonacionResumen::getCantidadBienes)
            .sum();
    }

    public int obtenerTotalOrganizacionesAyudadas(LocalDate desde, LocalDate hasta) {
        return (int) obtenerDonacionesParaCalculo(desde, hasta).stream()
            .map(DonacionResumen::getIdEntidadBeneficiaria)
            .filter(Objects::nonNull)
            .distinct()
            .count();
    }

    private List<DonacionResumen> filtrarPorRango(LocalDate desde, LocalDate hasta) {
        return donaciones.stream()
            .filter(donacion -> !donacion.getFechaDonacion().isBefore(desde) && !donacion.getFechaDonacion().isAfter(hasta))
            .toList();
    }

    private List<DonacionResumen> obtenerDonacionesParaCalculo(LocalDate desde, LocalDate hasta) {
        validarRangoOpcional(desde, hasta);
        return desde == null && hasta == null ? donaciones : filtrarPorRango(desde, hasta);
    }

    private void validarRangoOpcional(LocalDate desde, LocalDate hasta) {
        if ((desde == null && hasta != null) || (desde != null && hasta == null)) {
            throw new IllegalArgumentException("Las fechas 'desde' y 'hasta' deben enviarse juntas o ambas en null.");
        }
    }
}
