package com.donaciones.serviciodonacionesydonantes.persona.models;

import java.util.List;

public abstract class Persona {
    private List<Contacto> contactos;
    private Direccion direccion;
    private Documento documento;

    protected Persona(List<Contacto> contactos, Direccion direccion, Documento documento) {
        this.contactos = contactos;
        this.direccion = direccion;
        this.documento = documento;
    }

    public List<Contacto> getContactos() {
        return this.contactos;
    }

    public void setContactos(List<Contacto> contactos) {
        this.contactos = contactos;
    }

    public Direccion getDireccion() {
        return this.direccion;
    }

    public void setDireccion(Direccion direccion) {
        this.direccion = direccion;
    }

    public Documento getDocumento() {
        return this.documento;
    }

    public void setDocumento(Documento documento) {
        this.documento = documento;
    }

    public void agregarContacto(Contacto contacto) {
        this.contactos.add(contacto);
    }

    public void eliminarContacto(Contacto contacto) {
        this.contactos.remove(contacto);
    }

    public Contacto obtenerContactoPredeterminado() {
        for (Contacto contacto : contactos) {
            if (contacto.esPredeterminado()) {
                return contacto;
            }
        }
        return null;
    }

    public void cambiarContactoPredeterminado(TipoContacto tipo, String detalle) {
        Contacto predetActual = obtenerContactoPredeterminado();
        if (predetActual != null) {
            predetActual.toggleEsPredeterminado();
        }

        for (Contacto contacto : contactos) {
            if (contacto.getTipo() == tipo && contacto.getDetalle().equals(detalle)) {
                contacto.toggleEsPredeterminado();
                break;
            }
        }
    }
}
