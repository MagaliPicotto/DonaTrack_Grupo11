package com.notificaciones.servicioNotificaciones.models;

public class Contacto {
    private TipoContacto tipo;
    private String detalle;

    public Contacto(String tipoContactoStr, String detalle) {
        this.tipo = obtenerTipoContacto(tipoContactoStr);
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

    private TipoContacto obtenerTipoContacto(String tipoContactoStr) {
        if (tipoContactoStr.equalsIgnoreCase("email")) {
            return TipoContacto.EMAIL;
        } else if (tipoContactoStr.equalsIgnoreCase("sms")) {
            return TipoContacto.SMS;
        } else if (tipoContactoStr.equalsIgnoreCase("whatsapp")) {
            return TipoContacto.WHATSAPP;
        } else {
            throw new IllegalArgumentException("Tipo de contacto no válido: " + tipoContactoStr);
        }
    }
}
