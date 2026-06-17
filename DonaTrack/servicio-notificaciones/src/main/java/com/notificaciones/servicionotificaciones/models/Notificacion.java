package com.notificaciones.servicionotificaciones.models;

public class Notificacion {
    private String destinatario;
    private String texto;
    private EstadoNotificacion estado;

    public Notificacion(String destinatario, String texto, EstadoNotificacion estado) {
        this.destinatario = destinatario;
        this.texto = texto;
        this.estado = estado;
    }

    //Getters and Setters
    public String getDestinatario() {
        return destinatario;
    }

    public void setDestinatario(String destinatario) {
        this.destinatario = destinatario;
    }

    public String getTexto() {
        return texto;
    }

    public void setTexto(String texto) {
        this.texto = texto;
    }

    public EstadoNotificacion getEstado() {
        return estado;
    }

    public void setEstado(EstadoNotificacion estado) {
        this.estado = estado;
    }
}
