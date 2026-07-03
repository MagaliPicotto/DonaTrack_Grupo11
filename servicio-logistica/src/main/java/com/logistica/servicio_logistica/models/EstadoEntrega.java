package com.logistica.servicio_logistica.models;

import java.util.Date;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Un cambio de estado dentro del historial de una entrega")
public class EstadoEntrega {

    @Schema(description = "Fecha en la que se produjo el cambio de estado")
    private Date fechaCambio;

    @Schema(description = "Tipo de estado al que cambió la entrega")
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
