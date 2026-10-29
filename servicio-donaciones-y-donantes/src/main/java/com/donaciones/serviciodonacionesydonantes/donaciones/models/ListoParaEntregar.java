package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDateTime;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

@Entity
@DiscriminatorValue("LISTO_PARA_ENTREGAR")
public class ListoParaEntregar extends EstadoDonacion {

    /** Requerido por JPA. */
    protected ListoParaEntregar() {
    }

    public ListoParaEntregar(LocalDateTime fechaCambio) {
        super(fechaCambio);
    }

    public EstadoDonacion iniciarTraslado(DonacionIndependiente donacion) {
        return donacion.agregarEstado(new EnTraslado(LocalDateTime.now()));
    }
}
