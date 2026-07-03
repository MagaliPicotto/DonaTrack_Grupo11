package com.logistica.servicio_logistica.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Nuevo estado a registrar en el historial de una entrega")
public class ActualizarEstadoEntregaRequest {

    @Schema(
            description = "Nuevo estado de la entrega",
            example = "EN_TRASLADO",
            allowableValues = {"PENDIENTE", "EN_TRASLADO", "ENTREGADA", "NO_RECIBIDA"}
    )
    private String nuevoEstado;

    public ActualizarEstadoEntregaRequest(String nuevoEstado) {
        this.nuevoEstado = nuevoEstado;
    }

    public String getNuevoEstado() { return nuevoEstado; }
    public void setNuevoEstado(String nuevoEstado) { this.nuevoEstado = nuevoEstado; }
}
