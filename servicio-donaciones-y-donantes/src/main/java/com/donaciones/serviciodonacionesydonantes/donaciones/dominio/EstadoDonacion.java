package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public class EstadoDonacion {
    private LocalDate fechaCambio;
    private TipoEstadoDonacion tipoEstado;

    public EstadoDonacion(LocalDate fechaCambio, TipoEstadoDonacion tipoEstado) {
        this.fechaCambio = fechaCambio;
        this.tipoEstado = tipoEstado;
    }

    public LocalDate getFechaCambio() {
        return this.fechaCambio;
    }

    public void setFechaCambio(LocalDate fechaCambio) {
        this.fechaCambio = fechaCambio;
    }

    public TipoEstadoDonacion getTipoEstado() {
        return this.tipoEstado;
    }

    public void setTipoEstado(TipoEstadoDonacion tipoEstado) {
        this.tipoEstado = tipoEstado;
    }
}
