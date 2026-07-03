package com.logistica.servicio_logistica.models;

import java.util.Date;

public class EstadoEntrega {

    private Date fechaCambio;
    private TipoEstadoEntrega tipoEstado;

    public EstadoEntrega(Date fechaCambio, TipoEstadoEntrega tipoEstado) {
        this.fechaCambio = fechaCambio;
        this.tipoEstado = tipoEstado;
    }

    public Date getFechaCambio() { return fechaCambio; }
    public void setFechaCambio(Date fechaCambio) { this.fechaCambio = fechaCambio; }

    public TipoEstadoEntrega getTipoEstado() { return tipoEstado; }
    public void setTipoEstado(TipoEstadoEntrega tipoEstado) { this.tipoEstado = tipoEstado; }
}
