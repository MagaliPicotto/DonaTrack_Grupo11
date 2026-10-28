package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import io.swagger.v3.oas.annotations.media.Schema;

/** La necesidad ya pertenece a una entidad, así que identifica la opción completa. */
public record AsignarDTO(
    @Schema(example = "1")
    int idDonacion,
    @Schema(example = "1")
    int idNecesidad
) {}
