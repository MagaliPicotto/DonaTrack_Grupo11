package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

public class Asignado extends EstadoDonacion {
    public Asignado(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }

    public EstadoDonacion planificarRuta(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new ListoParaEntregar(LocalDateTime.now()));
    }
}
