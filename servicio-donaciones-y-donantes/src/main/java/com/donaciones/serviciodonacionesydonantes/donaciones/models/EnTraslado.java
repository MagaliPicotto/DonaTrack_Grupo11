package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("EN_TRASLADO")
public class EnTraslado extends EstadoDonacion {

    /** Requerido por JPA. */
    protected EnTraslado() {
    }

    public EnTraslado(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }

    public EstadoDonacion confirmarEntrega(DonacionIndependiente donacion, String patenteCamion) {
        return donacion.agregarEstado(new Entregado(LocalDateTime.now(), patenteCamion));
    }

    public EstadoDonacion marcarEntregaFallida(DonacionIndependiente donacion, String justificacion) {
        return donacion.agregarEstado(new EntregaFallida(LocalDateTime.now(), justificacion));
    }
}
