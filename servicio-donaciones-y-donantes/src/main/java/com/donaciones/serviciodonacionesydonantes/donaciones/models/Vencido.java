package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("VENCIDO")
public class Vencido extends EstadoDonacion {

    /** Requerido por JPA. */
    protected Vencido() {
    }

    public Vencido(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }
}
