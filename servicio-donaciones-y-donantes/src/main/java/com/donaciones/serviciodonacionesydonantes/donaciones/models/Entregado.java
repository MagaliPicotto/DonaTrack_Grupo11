package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("ENTREGADO")
public class Entregado extends EstadoDonacion {

    @Column(name = "patente", length = 10)
    private String camion;

    @Column(name = "ruta_foto_entrega", length = 255)
    private String rutaFotoEntrega;

    /** Requerido por JPA. */
    protected Entregado() {
    }

    public Entregado(LocalDateTime fechaCambio, String camion) {
        super(fechaCambio);
        this.camion = camion;
    }

    public String getCamion() {
        return this.camion;
    }

    public String getRutaFotoEntrega() {
        return this.rutaFotoEntrega;
    }

    public void setRutaFotoEntrega(String rutaFotoEntrega) {
        this.rutaFotoEntrega = rutaFotoEntrega;
    }
}
