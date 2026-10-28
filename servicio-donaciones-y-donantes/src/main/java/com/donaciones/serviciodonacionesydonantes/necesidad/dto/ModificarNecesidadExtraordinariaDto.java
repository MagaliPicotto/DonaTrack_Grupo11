package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** Solo lo editable de una extraordinaria (la situación y la subcategoría no se modifican). */
public record ModificarNecesidadExtraordinariaDto(
    @Schema(hidden = true)
    int id,
    @Schema(example = "Abrigos para adultos por ola de frío")
    String descripcion,
    @Schema(example = "40")
    float cantidadSolicitada
) {
    public ModificarNecesidadExtraordinariaDto conId(int nuevoId) {
        return new ModificarNecesidadExtraordinariaDto(nuevoId, descripcion, cantidadSolicitada);
    }
}
