package com.donaciones.serviciodonacionesydonantes.persona.models;

public class Documento {
    private TipoDocumento tipo;
    private String detalle;

    public Documento(TipoDocumento tipo, String detalle) {
        this.tipo = tipo;
        this.detalle = detalle;
    }

    public TipoDocumento getTipo() {
        return this.tipo;
    }

    public void setTipo(TipoDocumento tipo) {
        this.tipo = tipo;
    }

    public String getDetalle() {
        return this.detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }
}
