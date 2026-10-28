package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;

public class AsignarDTO {
    @Schema(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    private UUID idDonacion;

    @Schema(example = "30555555555")
    private String documentoEntidad;

    public AsignarDTO(UUID idDonacion, String documentoEntidad) {
        this.idDonacion = idDonacion;
        this.documentoEntidad = documentoEntidad;
    }

    public UUID getIdDonacion() {
        return this.idDonacion;
    }

    public String getDocumentoEntidad() {
        return this.documentoEntidad;
    }
}
