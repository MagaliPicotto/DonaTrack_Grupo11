package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

public class AsignarDTO {
    private int idDonacion;
    private String documentoEntidad;

    public AsignarDTO(int idDonacion, String documentoEntidad) {
        this.idDonacion = idDonacion;
        this.documentoEntidad = documentoEntidad;
    }

    public int getIdDonacion() {
        return this.idDonacion;
    }

    public String getDocumentoEntidad() {
        return this.documentoEntidad;
    }
}
