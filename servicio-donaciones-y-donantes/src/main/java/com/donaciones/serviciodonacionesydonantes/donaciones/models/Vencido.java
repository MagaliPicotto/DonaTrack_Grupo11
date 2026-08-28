package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

public class Vencido extends EstadoDonacion {
    public Vencido(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }
}
