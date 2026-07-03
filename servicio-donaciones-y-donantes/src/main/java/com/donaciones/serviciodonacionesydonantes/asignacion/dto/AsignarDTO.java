package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

public class AsignarDTO {
    private String idDonante;
    private String indexEntidad;

    public AsignarDTO(String idDonante, String indexEntidad) {
        this.idDonante = idDonante;
        this.indexEntidad = indexEntidad;
    }

    public String getIdDonante() {
        return this.idDonante;
    }

    public String getIndexEntidad() {
        return indexEntidad;
    }
}
