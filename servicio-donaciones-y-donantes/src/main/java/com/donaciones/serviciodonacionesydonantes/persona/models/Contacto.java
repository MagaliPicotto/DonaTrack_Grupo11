package com.donaciones.serviciodonacionesydonantes.persona.models;

public class Contacto {
    private TipoContacto tipo;
    private String detalle;
    private boolean esPredeterminado;
    
    public Contacto(TipoContacto tipo, String detalle) {
        this(tipo, detalle, false);
    }

    public Contacto(TipoContacto tipo, String detalle, boolean esPredeterminado) {
        this.tipo = tipo;
        this.detalle = detalle;
        this.esPredeterminado = esPredeterminado;
    }

    public TipoContacto getTipo() {
        return this.tipo;
    }

    public void setTipo(TipoContacto tipo) {
        this.tipo = tipo;
    }

    public String getDetalle() {
        return this.detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public boolean esPredeterminado() {
        return this.esPredeterminado;
    }

    public void toggleEsPredeterminado() {
        this.esPredeterminado = !this.esPredeterminado;
    }
}