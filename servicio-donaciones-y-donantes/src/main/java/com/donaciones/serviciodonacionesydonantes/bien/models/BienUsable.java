package com.donaciones.serviciodonacionesydonantes.bien.models;

import java.util.Objects;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;

/** Misma tabla {@code bien}. {@code usado} queda null en un perecedero. */
@Entity
@DiscriminatorValue("USABLE")
public class BienUsable extends Bien {

    @Column(name = "usado")
    private Boolean usado;

    /** Requerido por JPA. */
    protected BienUsable() {
    }

    public BienUsable(Subcategoria subcategoria, String descripcion, Float cantidad, String rutaFoto, Boolean usado) {
        super(subcategoria, descripcion, cantidad, rutaFoto);
        this.usado = usado;
    }

    @Override
    public boolean compararCon(Bien bien) {
        if (!super.compararCon(bien)) {
            return false;
        }

        if (!(bien instanceof BienUsable otro)) {
            return false;
        }

        return Objects.equals(this.usado, otro.usado);
    }

    public Boolean getUsado() {
        return usado;
    }

    public void setUsado(Boolean usado) {
        this.usado = usado;
    }
}
