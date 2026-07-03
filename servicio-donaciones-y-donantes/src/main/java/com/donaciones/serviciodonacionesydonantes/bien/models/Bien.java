package com.donaciones.serviciodonacionesydonantes.bien.models;

public abstract class Bien{

    protected Subcategoria subCategoria;
    protected String descripcion;
    protected Float cantidad;
    protected String rutaFoto;

    public Bien(Subcategoria subCategoria, String descripcion, Float cantidad, String rutaFoto){
    this.subCategoria = subCategoria;
    this.descripcion = descripcion;
    this.cantidad = cantidad;
    this.rutaFoto = rutaFoto;
    }
    
    // Metodo abstracto para que cada criterio lo implemente
    public abstract CriterioSegmentacion obtenerCriterioSegmentacion();
    
        public Subcategoria getSubCategoria() {
        return subCategoria;
    }

    public void setSubCategoria(Subcategoria subCategoria) {
        this.subCategoria = subCategoria;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Float getCantidad() {
        return cantidad;
    }

    public void setCantidad(Float cantidad) {
        this.cantidad = cantidad;
    }

    public String getRutaFoto() {
        return rutaFoto;
    }

    public void setRutaFoto(String rutaFoto) {
        this.rutaFoto = rutaFoto;
    }
}
