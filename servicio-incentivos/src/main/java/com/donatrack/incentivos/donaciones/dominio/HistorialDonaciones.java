package com.donatrack.incentivos.donaciones.dominio;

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

    public int obtenerUltimaRachaMeses() {
        if (donaciones.isEmpty()) {
            return 0;
        }

        List<YearMonth> mesesConDonaciones = donaciones.stream()
            .map(donacion -> YearMonth.from(donacion.getFechaDonacion()))
            .distinct()
            .sorted()
            .toList();

        YearMonth ultimoMesConDonacion = mesesConDonaciones.get(mesesConDonaciones.size() - 1);
        YearMonth mesActual = YearMonth.now();

        if (ultimoMesConDonacion.isBefore(mesActual.minusMonths(1))) {
            return 0;
        }

        int ultimaRacha = 1;

        for (int i = mesesConDonaciones.size() - 1; i > 0; i--) {
            YearMonth mesIterado = mesesConDonaciones.get(i);
            YearMonth mesAnterior = mesesConDonaciones.get(i - 1);

            if (mesAnterior.plusMonths(1).equals(mesIterado)) {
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
            .map(DonacionResumen::getDocumentoEntidadBeneficiaria)
            .filter(Objects::nonNull)
            .distinct()
            .count();
    }

    /** Donantes distintos que donaron en el rango (desde/hasta pueden ser null). */
    public int obtenerTotalDonantesActivos(LocalDate desde, LocalDate hasta) {
        return (int) obtenerDonacionesParaCalculo(desde, hasta).stream()
            .map(DonacionResumen::getIdDonante)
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
