package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public abstract class EstadoDonacion {
    private LocalDate fechaCambio;

    public EstadoDonacion(LocalDate fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public LocalDate getFechaCambio() {
        return this.fechaCambio;
    }

    public void setFechaCambio(LocalDate fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public boolean esAsignado() {
        return false;
    }
}
