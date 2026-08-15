package com.logistica.servicio_logistica.entrega.models;

import java.time.LocalDate;

public class EstadoEntrega {
    private LocalDate fecha;
    private Estado estado;

    public EstadoEntrega(Estado estado) {
        this.fecha = fecha;
        this.estado = estado;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public String getEstado() {
        return estado;
    }
}
