package com.donatrack.incentivos.donaciones.client.dto;

import java.time.LocalDate;

public record DonacionHistorialItem(
    Integer idDonacion,
    Integer idDonante,
    String descripcionDonacion,
    String subcategoria,
    Float cantidadTotal,
    String estado,
    LocalDate fechaAsignacion,
    LocalDate fechaVencimiento,
    String organizacionCuit
) {
}
