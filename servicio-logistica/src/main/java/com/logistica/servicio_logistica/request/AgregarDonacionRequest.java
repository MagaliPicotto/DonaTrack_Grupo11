package com.logistica.servicio_logistica.request;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Solo se envía el id de la donación (administrada por el servicio de
 * donaciones); este servicio no tiene acceso a su clase de dominio.
 */
@Schema(description = "Id de la donación a sumar a la carga de una entrega")
public class AgregarDonacionRequest {

    @Schema(description = "Id de la donación en el servicio de donaciones", example = "1")
    private Long idDonacion;

    public AgregarDonacionRequest(Long idDonacion) {
        this.idDonacion = idDonacion;
    }

    public Long getIdDonacion() { return idDonacion; }
    public void setIdDonacion(Long idDonacion) { this.idDonacion = idDonacion; }
}
