package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

public class AsignarDTO {
    private int idDonante;
    private String documentoEntidad;

    public AsignarDTO(int idDonante, String documentoEntidad) {
        this.idDonante = idDonante;
        this.documentoEntidad = documentoEntidad;
    }

    public int getIdDonante() {
        return this.idDonante;
    }

    public String getDocumentoEntidad() {
        return this.documentoEntidad;
    }
}
