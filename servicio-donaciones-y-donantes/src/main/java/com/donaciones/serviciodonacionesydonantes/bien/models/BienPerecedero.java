package com.donaciones.serviciodonacionesydonantes.bien.models;

import java.time.LocalDate;
import java.util.Objects;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

public class BienPerecedero extends Bien {

    private LocalDate fechaVencimiento;

    public BienPerecedero(
        Subcategoria subCategoria,
        String descripcion,
        Float cantidad,
        String rutaFoto,
        LocalDate fechaVencimiento
    ) {
        super(subCategoria, descripcion, cantidad, rutaFoto);
        this.fechaVencimiento = fechaVencimiento;
    }

    @Override
    public boolean compararCon(Bien bien) {
        if (!super.compararCon(bien)) {
            return false;
        }

        if (!(bien instanceof BienPerecedero otro)) {
            return false;
        }

        return Objects.equals(this.fechaVencimiento, otro.fechaVencimiento);
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }
}
