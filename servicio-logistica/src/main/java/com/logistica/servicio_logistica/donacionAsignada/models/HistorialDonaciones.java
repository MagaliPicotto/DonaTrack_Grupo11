package com.logistica.servicio_logistica.donacionAsignada.models;

import java.time.LocalDate;
import java.util.List;

public class HistorialDonaciones {
    private final LocalDate fecha;
    private final List<DonacionAsignada> donaciones;

    public HistorialDonaciones(List<DonacionAsignada> donaciones) {
        this.fecha = LocalDate.now();
        this.donaciones = donaciones;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public List<DonacionAsignada> getDonaciones() {
        return donaciones;
    }
}
