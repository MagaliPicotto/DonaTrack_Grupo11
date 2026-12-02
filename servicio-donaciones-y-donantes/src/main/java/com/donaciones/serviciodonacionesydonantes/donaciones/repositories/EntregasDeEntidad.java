package com.donaciones.serviciodonacionesydonantes.donaciones.repositories;

import java.time.LocalDate;

/** Donaciones entregadas a una entidad y la fecha de la última entrega (null si no recibió ninguna). */
public record EntregasDeEntidad(long cantidad, LocalDate ultimaEntrega) {

    public static final EntregasDeEntidad NINGUNA = new EntregasDeEntidad(0, null);
}
