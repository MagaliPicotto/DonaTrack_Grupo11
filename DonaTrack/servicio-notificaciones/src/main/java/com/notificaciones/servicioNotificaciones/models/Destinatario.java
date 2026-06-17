package com.notificaciones.servicioNotificaciones.models;

public class Destinatario {
    private Long idPersona;
    private String nombre;
    private String apellido;
    private Contacto contacto;

    public Destinatario() {
    }

    public Destinatario(Long idPersona, String nombre, String apellido, Contacto contacto) {
        this.idPersona = idPersona;
        this.nombre = nombre;
        this.apellido = apellido;
        this.contacto = contacto;
    }

    //Getters and Setters
    public Long getIdPersona() {
        return idPersona;
    }

    public void setIdPersona(Long idPersona) {
        this.idPersona = idPersona;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public Contacto getContacto() {
        return contacto;
    }

    public void setContacto(Contacto contacto) {
        this.contacto = contacto;
    }
}
