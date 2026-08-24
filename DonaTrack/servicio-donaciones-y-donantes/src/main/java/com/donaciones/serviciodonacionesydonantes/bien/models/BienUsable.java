package com.donaciones.serviciodonacionesydonantes.bien.models;

import java.util.Objects;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

public class BienUsable extends Bien {

    private Boolean usado;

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
