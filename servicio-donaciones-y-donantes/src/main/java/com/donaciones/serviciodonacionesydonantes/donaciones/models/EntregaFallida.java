package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDate;

public class EntregaFallida extends EstadoDonacion {
    public EntregaFallida(LocalDate fechaCambio) {
        super(fechaCambio);
    }
}
