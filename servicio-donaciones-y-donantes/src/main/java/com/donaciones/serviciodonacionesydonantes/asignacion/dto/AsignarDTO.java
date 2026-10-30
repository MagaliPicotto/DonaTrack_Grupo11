package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.util.UUID;

import io.swagger.v3.oas.annotations.media.Schema;

/** La necesidad ya pertenece a una entidad, así que identifica la opción completa. */
public record AsignarDTO(
    @Schema(example = "3fa85f64-5717-4562-b3fc-2c963f66afa6")
    UUID idDonacion,
    @Schema(example = "9b2c7e1a-4d3f-4f6e-8a51-0c1d2e3f4a5b")
    UUID idNecesidad
) {}
