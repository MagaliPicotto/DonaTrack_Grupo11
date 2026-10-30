package com.donatrack.incentivos.donaciones.client.dto;

import java.time.LocalDate;
import java.util.UUID;

public record DonacionHistorialItem(
    UUID idDonacion,
    UUID idDonante,
    String descripcionDonacion,
    String subcategoria,
    Float cantidadTotal,
    String estado,
    LocalDate fechaAsignacion,
    LocalDate fechaVencimiento,
    String organizacionCuit
) {
}
