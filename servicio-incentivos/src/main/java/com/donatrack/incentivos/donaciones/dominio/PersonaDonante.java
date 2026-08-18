package com.donatrack.incentivos.donaciones.dominio;

import java.util.List;

import com.donatrack.incentivos.perfil.dominio.Documento;

public class PersonaDonante {

    private Documento documento;
    private String nombre;
    private String apellido;
    private List<ContactoDonante> contactos;

    public PersonaDonante(Documento documento, String nombre, String apellido) {
        this(documento, nombre, apellido, List.of());
    }

    public PersonaDonante(Documento documento, String nombre, String apellido, List<ContactoDonante> contactos) {
        this.documento = documento;
        this.nombre = nombre;
        this.apellido = apellido;
        this.contactos = contactos == null ? List.of() : contactos;
    }

    public Documento getDocumento() {
        return documento;
    }

    public void setDocumento(Documento documento) {
        this.documento = documento;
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

    public List<ContactoDonante> getContactos() {
        return contactos;
    }

    public void setContactos(List<ContactoDonante> contactos) {
        this.contactos = contactos == null ? List.of() : contactos;
    }
}
