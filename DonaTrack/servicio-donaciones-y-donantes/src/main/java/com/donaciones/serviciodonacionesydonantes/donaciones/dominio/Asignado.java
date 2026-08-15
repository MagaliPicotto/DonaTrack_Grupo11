package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public class Asignado extends EstadoDonacion {
    public Asignado(LocalDate fechaCambio) {
        super(fechaCambio);
    }

    @Override
    public boolean esAsignado() {
        return true;
    }
}
