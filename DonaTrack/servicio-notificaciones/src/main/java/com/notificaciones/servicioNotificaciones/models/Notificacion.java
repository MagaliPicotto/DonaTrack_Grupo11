package com.notificaciones.servicioNotificaciones.models;

public class Notificacion {
    private Contacto contacto;
    private String mensaje;
    private EstadoNotificacion estado;

    public Notificacion(String tipoContacto, String detalleContacto, String mensaje) {
        this.contacto = new Contacto(tipoContacto, detalleContacto);
        this.mensaje = mensaje;
        this.estado = EstadoNotificacion.PENDIENTE;
    }

    public Contacto getContacto() {
        return contacto;
    }

    public void setContacto(Contacto contacto) {
        this.contacto = contacto;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public EstadoNotificacion getEstado() {
        return estado;
    }

    public void setEstado(EstadoNotificacion estado) {
        this.estado = estado;
    }
}
