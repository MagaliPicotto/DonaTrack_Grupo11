package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;

import io.swagger.v3.oas.annotations.media.Schema;

/** Solo lo editable de una recurrente. El id lo toma el controller del path. */
public record ModificarNecesidadRecurrenteDto(
    @Schema(hidden = true)
    UUID id,
    @Schema(example = "Leche para el desayuno y la merienda")
    String descripcion,
    @Schema(example = "60", description = "Cambia solo el período actual; los nuevos replican esta cantidad.")
    float cantidadSolicitada,
    @Schema(example = "QUINCENAL", description = "Opcional. Si cambia, rige ya y se recalcula el fin del período actual.")
    TipoPeriodo tipoPeriodo
) {
    public ModificarNecesidadRecurrenteDto conId(UUID nuevoId) {
        return new ModificarNecesidadRecurrenteDto(nuevoId, descripcion, cantidadSolicitada, tipoPeriodo);
    }
}
