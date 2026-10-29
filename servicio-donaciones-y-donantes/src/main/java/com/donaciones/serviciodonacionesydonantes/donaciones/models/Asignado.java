package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("ASIGNADO")
public class Asignado extends EstadoDonacion {

    /** Requerido por JPA. */
    protected Asignado() {
    }

    public Asignado(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }

    public EstadoDonacion planificarRuta(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new ListoParaEntregar(LocalDateTime.now()));
    }
}
