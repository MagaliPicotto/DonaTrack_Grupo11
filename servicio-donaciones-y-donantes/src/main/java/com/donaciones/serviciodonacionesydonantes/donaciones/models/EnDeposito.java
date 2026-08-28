package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

public class EnDeposito extends EstadoDonacion {
    public EnDeposito(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }

    public EstadoDonacion asignar(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new Asignado(LocalDateTime.now()));
    }

    public EstadoDonacion marcarVencido(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new Vencido(LocalDateTime.now()));
    }
}
