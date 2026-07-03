package com.donatrack.incentivos.donaciones.client.dto;

import java.time.LocalDate;

public record DonacionHistorialItem(
    Long idDonacion,
    LocalDate fecha,
    int cantidadBienesDonados,
    Long organizacionId,
    boolean exitosa
) {
}
