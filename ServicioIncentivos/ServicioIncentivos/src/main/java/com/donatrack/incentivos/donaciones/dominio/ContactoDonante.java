package com.donatrack.incentivos.donaciones.dominio;

public class ContactoDonante {

    private TipoContacto tipo;
    private String detalle;
    private Boolean esPredeterminado;

    public ContactoDonante(TipoContacto tipo, String detalle, Boolean esPredeterminado) {
        this.tipo = tipo;
        this.detalle = detalle;
        this.esPredeterminado = esPredeterminado;
    }

    public TipoContacto getTipo() {
        return tipo;
    }

    public void setTipo(TipoContacto tipo) {
        this.tipo = tipo;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public Boolean getEsPredeterminado() {
        return esPredeterminado;
    }

    public void setEsPredeterminado(Boolean esPredeterminado) {
        this.esPredeterminado = esPredeterminado;
    }
}
