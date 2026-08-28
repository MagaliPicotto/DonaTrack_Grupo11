package com.donaciones.serviciodonacionesydonantes.persona.models;

import io.swagger.v3.oas.annotations.media.Schema;

public class Contacto {
    @Schema(example = "WHATSAPP")
    private TipoContacto tipo;
    @Schema(example = "+5491112345678")
    private String detalle;
    @Schema(example = "false")
    private boolean esPredeterminado;

    public Contacto() {
    }
    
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

    public void setEsPredeterminado(boolean esPredeterminado) {
        this.esPredeterminado = esPredeterminado;
    }

    public void toggleEsPredeterminado() {
        this.esPredeterminado = !this.esPredeterminado;
    }
}
