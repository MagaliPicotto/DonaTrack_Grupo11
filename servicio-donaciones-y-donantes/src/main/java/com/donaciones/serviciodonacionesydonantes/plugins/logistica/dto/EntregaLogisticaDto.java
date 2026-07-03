package com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto;

public class EntregaLogisticaDto {
    private Long idDonacion;
    private String estadoActual;

    public EntregaLogisticaDto() {
    }

    public Long getIdDonacion() {
        return idDonacion;
    }

    public void setIdDonacion(Long idDonacion) {
        this.idDonacion = idDonacion;
    }

    public String getEstadoActual() {
        return estadoActual;
    }

    public void setEstadoActual(String estadoActual) {
        this.estadoActual = estadoActual;
    }
}
