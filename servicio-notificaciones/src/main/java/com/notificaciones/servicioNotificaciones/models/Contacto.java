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

    public static TipoContacto obtenerTipoContacto(String tipoContactoStr) {
        return switch (tipoContactoStr.toUpperCase()) {
            case "EMAIL", "MAIL" -> TipoContacto.MAIL;
            case "WHATSAPP" -> TipoContacto.WHATSAPP;
            case "SMS" -> TipoContacto.SMS;
            default -> throw new IllegalArgumentException("Tipo de contacto no soportado: " + tipoContactoStr);
        };
    }
}
