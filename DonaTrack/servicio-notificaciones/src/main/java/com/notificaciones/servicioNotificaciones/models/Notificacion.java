package com.notificaciones.servicioNotificaciones.models;

public class Notificacion {
    private Destinatario destinatario;
    private String texto;
    private EstadoNotificacion estado;

    public Notificacion() {
    }

    public Notificacion(Destinatario destinatario, String texto, EstadoNotificacion estado) {
        this.destinatario = destinatario;
        this.texto = texto;
        this.estado = estado;
    }

    //Getters and Setters
    public Destinatario getDestinatario() {
        return destinatario;
    }

    public void setDestinatario(Destinatario destinatario) {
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
