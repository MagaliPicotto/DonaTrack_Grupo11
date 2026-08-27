package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public class AsignarDTO {
    @Schema(example = "1")
    private int idDonacion;

    @Schema(example = "30555555555")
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
