package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("ENTREGA_FALLIDA")
public class EntregaFallida extends EstadoDonacion {

    @Column(name = "justificacion_fallida", length = 50)
    private String justificacion;

    /** Requerido por JPA. */
    protected EntregaFallida() {
    }

    public EntregaFallida(LocalDateTime fechaCambio, String justificacion) {
        super(fechaCambio);
        this.justificacion = justificacion;
    }

    public String getJustificacion() {
        return this.justificacion;
    }

    public EstadoDonacion retornarAsignado(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new Asignado(LocalDateTime.now()));
    }
}
