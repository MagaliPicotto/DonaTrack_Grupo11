package com.logistica.servicio_logistica.entrega.models;

import java.time.LocalDate;

import org.springframework.data.mongodb.core.mapping.Field;

public class EstadoEntrega {
    
    @Field("fecha")
    private LocalDate fecha;

    @Field ("estado")
    private Estado estado;


    public EstadoEntrega() {
        this.fecha = null;
        this.estado = null;
    }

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
