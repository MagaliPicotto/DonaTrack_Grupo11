package com.donaciones.serviciodonacionesydonantes.bien.models;

public class BienUsable extends Bien {

    private Boolean usado;

    public BienUsable(Subcategoria subcategoria, String descripcion, Float cantidad, String rutaFoto, Boolean usado){
    super(subcategoria, descripcion, cantidad, rutaFoto);
    this.usado = usado;
    }

    @Override
    public CriterioSegmentacion obtenerCriterioSegmentacion() {
        return new CriterioSegmentacion(this.subCategoria, null, this.usado);
    }

    public Boolean getUsado() {
    return usado;
    }

    public void setUsado(Boolean usado) {
    this.usado = usado;
    }
}