package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public class EnTraslado extends EstadoDonacion {
    public EnTraslado(LocalDate fechaCambio) {
        super(fechaCambio);
    }
}
