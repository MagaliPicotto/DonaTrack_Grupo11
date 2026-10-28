package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/** Solo lo editable de una extraordinaria (la situación y la subcategoría no se modifican). */
public record ModificarNecesidadExtraordinariaDto(
    @Schema(hidden = true)
    UUID id,
    @Schema(example = "Abrigos para adultos por ola de frío")
    String descripcion,
    @Schema(example = "40")
    float cantidadSolicitada
) {
    public ModificarNecesidadExtraordinariaDto conId(UUID nuevoId) {
        return new ModificarNecesidadExtraordinariaDto(nuevoId, descripcion, cantidadSolicitada);
    }
}
