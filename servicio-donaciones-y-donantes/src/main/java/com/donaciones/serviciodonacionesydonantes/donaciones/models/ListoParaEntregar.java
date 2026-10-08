package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

public class ListoParaEntregar extends EstadoDonacion {
    public ListoParaEntregar(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }

    public EstadoDonacion iniciarTraslado(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new EnTraslado(LocalDateTime.now()));
    }
}
