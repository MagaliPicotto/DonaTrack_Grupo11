package com.donaciones.serviciodonacionesydonantes.bien.models;

import java.time.LocalDate;

public class BienPerecedero extends Bien {

    private LocalDate fechaVencimiento;

    public BienPerecedero(
        Subcategoria subCategoria,
        String descripcion,
        Float cantidad,
        String rutaFoto,
        Float peso,
        Float altura,
        Float volumen,
        LocalDate fechaVencimiento
    ) {
        super(subCategoria, descripcion, cantidad, rutaFoto, peso, altura, volumen);
        this.fechaVencimiento = fechaVencimiento;
    }

    @Override
    public CriterioSegmentacion obtenerCriterioSegmentacion() {
        return new CriterioSegmentacion(this.subCategoria, this.fechaVencimiento, null);
    }

    public LocalDate getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }
}
