package com.donaciones.serviciodonacionesydonantes.necesidad.dto;

public class NecesidadExtraordinariaDto {
    private String nombreSubcategoria;
    private String descripcion;
    private float cantidad;
    private String documentoEntidad;
    private String situacion;

    public NecesidadExtraordinariaDto() {}

    public NecesidadExtraordinariaDto(String nombreSubcategoria, String descripcion, float cantidad, String documentoEntidad, String situacion) {
        this.nombreSubcategoria = nombreSubcategoria;
        this.descripcion = descripcion;
        this.cantidad = cantidad;
        this.documentoEntidad = documentoEntidad;
        this.situacion = situacion;
    }
    
    public String getNombreSubcategoria() { return nombreSubcategoria; }
    public String getDescripcion() { return descripcion; }
    public float getCantidad() { return cantidad; }
    public String getDocumentoEntidad() { return documentoEntidad; }
    public String getSituacion() { return situacion; }
}
