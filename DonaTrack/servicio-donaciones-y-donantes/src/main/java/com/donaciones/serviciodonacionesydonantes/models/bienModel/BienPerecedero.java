package com.donaciones.serviciodonacionesydonantes.models.bienModel;

import java.time.LocalDate;

import com.donaciones.serviciodonacionesydonantes.models.categoriaModel.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.CriterioSegmentacion;

public class BienPerecedero extends Bien {
    private LocalDate fechaVencimiento;

    public BienPerecedero(Subcategoria subcategoria, String descripcion, float cantidad, String rutaFoto, LocalDate fechaVencimiento) {
        super(subcategoria, descripcion, cantidad, rutaFoto);
        this.fechaVencimiento = fechaVencimiento;
    }

    @Override
    public CriterioSegmentacion obtenerCriterioSegmentacion() {
        return new CriterioSegmentacion(this.subcategoria, fechaVencimiento, null);
    }

    public LocalDate getFechaVencimiento() {
        return this.fechaVencimiento;
    }

    public void setFechaVencimiento(LocalDate fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }
}

