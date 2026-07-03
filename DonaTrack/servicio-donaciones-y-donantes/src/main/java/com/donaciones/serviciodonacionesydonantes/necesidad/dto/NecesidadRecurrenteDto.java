package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

public class NecesidadRecurrenteDto {
    private String nombreSubcategoria;
    private String descripcion;
    private float cantidad;
    private String documentoEntidad;

    public NecesidadRecurrenteDto() {}

    public NecesidadRecurrenteDto(String nombreSubcategoria, String descripcion, float cantidad, String documentoEntidad, String tipoPeriodo) {
        this.nombreSubcategoria = nombreSubcategoria;
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.documentoEntidad = documentoEntidad;
    }
    
    public String getNombreSubcategoria() { return nombreSubcategoria; }
    public String getDescripcion() { return descripcion; }
    public float getCantidad() { return cantidad; }
    public String getDocumentoEntidad() { return documentoEntidad; }
}
