package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;

public class Vencido extends EstadoDonacion {
    public Vencido(LocalDate fechaCambio) {
        super(fechaCambio);
    }
}
