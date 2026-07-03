package com.donaciones.serviciodonacionesydonantes.bien.models;

public class BienUsable extends Bien {

    private Boolean usado;

    public BienUsable(
        Subcategoria subCategoria,
        String descripcion,
        Float cantidad,
        String rutaFoto,
        Float peso,
        Float altura,
        Float volumen,
        Boolean usado
    ) {
        super(subCategoria, descripcion, cantidad, rutaFoto, peso, altura, volumen);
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
