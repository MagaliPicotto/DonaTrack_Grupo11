package com.logistica.servicio_logistica.request;

public class ActualizarEstadoEntregaRequest {

    private String nuevoEstado;

    public ActualizarEstadoEntregaRequest(String nuevoEstado) {
        this.nuevoEstado = nuevoEstado;
    }

    public String getNuevoEstado() { return nuevoEstado; }
    public void setNuevoEstado(String nuevoEstado) { this.nuevoEstado = nuevoEstado; }
}
