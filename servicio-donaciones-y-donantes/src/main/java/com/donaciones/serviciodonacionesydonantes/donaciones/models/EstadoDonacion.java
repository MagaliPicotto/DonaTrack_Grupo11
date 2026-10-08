package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

public abstract class EstadoDonacion {
    private final LocalDateTime fechaCambio;

    public EstadoDonacion(LocalDateTime fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public LocalDateTime getFechaCambio() {
        return this.fechaCambio;
    }
}
