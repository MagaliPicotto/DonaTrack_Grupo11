package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

public class Entregado extends EstadoDonacion {
    private final String camion;

    public Entregado(LocalDateTime fechaCambio, String camion) {
        super(fechaCambio);
        this.camion = camion;
    }

    public String getCamion() {
        return this.camion;
    }
}
