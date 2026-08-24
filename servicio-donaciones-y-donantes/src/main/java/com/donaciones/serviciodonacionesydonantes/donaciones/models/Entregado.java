package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDate;

public class Entregado extends EstadoDonacion {
    public Entregado(LocalDate fechaCambio) {
        super(fechaCambio);
    }
}
