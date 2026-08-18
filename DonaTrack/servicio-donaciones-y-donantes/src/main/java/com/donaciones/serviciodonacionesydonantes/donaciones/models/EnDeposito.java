package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDate;

public class EnDeposito extends EstadoDonacion {
    public EnDeposito(LocalDate fechaCambio) {
        super(fechaCambio);
    }
}
