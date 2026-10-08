package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

public class EntregaFallida extends EstadoDonacion {
    private final String justificacion;

    public EntregaFallida(LocalDateTime fechaCambio, String justificacion) {
        super(fechaCambio);
        this.justificacion = justificacion;
    }

    public String getJustificacion() {
        return this.justificacion;
    }
}
