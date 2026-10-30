package com.donatrack.incentivos.donaciones.dominio;

import java.util.List;
import java.util.UUID;

public class PersonaDonante {

    private UUID idPersona;
    private String nombre;
    private String apellido;
    private String razonSocial;
    private List<ContactoDonante> contactos;

    public PersonaDonante(UUID idPersona, String nombre, String apellido) {
        this(idPersona, nombre, apellido, null, List.of());
    }

    public PersonaDonante(
        UUID idPersona,
        String nombre,
        String apellido,
        String razonSocial,
        List<ContactoDonante> contactos
    ) {
        this.idPersona = idPersona;
        this.nombre = nombre;
        this.apellido = apellido;
        this.razonSocial = razonSocial;
        this.contactos = contactos == null ? List.of() : contactos;
    }

    public UUID getIdPersona() {
        return idPersona;
    }

    public void setIdPersona(UUID idPersona) {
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

    public String getRazonSocial() {
        return razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public List<ContactoDonante> getContactos() {
        return contactos;
    }

    public void setContactos(List<ContactoDonante> contactos) {
        this.contactos = contactos == null ? List.of() : contactos;
    }

    /** Razón social si es persona jurídica; si no, nombre y apellido. */
    public String getNombreVisible() {
        if (razonSocial != null && !razonSocial.isBlank()) {
            return razonSocial;
        }
        return ((nombre == null ? "" : nombre) + " " + (apellido == null ? "" : apellido)).trim();
    }
}
