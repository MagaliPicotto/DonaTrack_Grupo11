package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("EN_DEPOSITO")
public class EnDeposito extends EstadoDonacion {

    /** Requerido por JPA. */
    protected EnDeposito() {
    }

    public EnDeposito(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }

    public EstadoDonacion asignar(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new Asignado(LocalDateTime.now()));
    }

    public EstadoDonacion marcarVencido(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new Vencido(LocalDateTime.now()));
    }
}
