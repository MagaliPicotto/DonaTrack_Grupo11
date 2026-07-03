package com.logistica.servicio_logistica.request;

/**
 * Solo se envía el id de la donación (administrada por el servicio de
 * donaciones); este servicio no tiene acceso a su clase de dominio.
 */
public class AgregarDonacionRequest {

    private Long idDonacion;

    public AgregarDonacionRequest(Long idDonacion) {
        this.idDonacion = idDonacion;
    }

    public Long getIdDonacion() { return idDonacion; }
    public void setIdDonacion(Long idDonacion) { this.idDonacion = idDonacion; }
}
