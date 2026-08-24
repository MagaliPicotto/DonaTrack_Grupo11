package com.logistica.servicio_logistica.entrega.models;

import java.time.LocalDate;

public class EstadoEntrega {
    private final LocalDate fecha;
    private final Estado estado;

    public EstadoEntrega(Estado estado) {
        this.fecha = LocalDate.now();
        this.estado = estado;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public Estado getEstado() {
        return estado;
    }
}
