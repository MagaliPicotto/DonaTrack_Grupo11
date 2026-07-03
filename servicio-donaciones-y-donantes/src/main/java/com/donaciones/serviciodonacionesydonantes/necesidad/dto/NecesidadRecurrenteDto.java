package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.TipoPeriodo;

public class NecesidadRecurrenteDto {
    private String nombreSubcategoria;
    private String descripcion;
    private float cantidad;
    private String documentoEntidad;
    private TipoPeriodo tipoPeriodo;

    public NecesidadRecurrenteDto() {}

    public NecesidadRecurrenteDto(String nombreSubcategoria, String descripcion, float cantidad, String documentoEntidad,
        TipoPeriodo tipoPeriodo) {
        this.nombreSubcategoria = nombreSubcategoria;
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.documentoEntidad = documentoEntidad;
        this.tipoPeriodo = tipoPeriodo;
    }

    public String getNombreSubcategoria() { return nombreSubcategoria; }
    public String getDescripcion() { return descripcion; }
    public float getCantidad() { return cantidad; }
    public String getDocumentoEntidad() { return documentoEntidad; }
    public TipoPeriodo getTipoPeriodo() { return tipoPeriodo; }
}
