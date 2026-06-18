package com.notificaciones.servicioNotificaciones.models;

public class Contacto {
    private TipoContacto tipo;
    private String detalle;

    public Contacto() {
    }

    public Contacto(TipoContacto tipo, String detalle) {
        this.tipo = tipo;
        this.detalle = detalle;
    }

    //Getters and Setters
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
}
