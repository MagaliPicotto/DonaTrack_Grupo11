package com.donaciones.serviciodonacionesydonantes.persona.models;

import java.util.List;

public class PersonaJuridica extends Persona {
    private String razonSocial;
    private List<PersonaHumana> representantes;
    private TipoJuridico tipo;
    private String rubro;

    public PersonaJuridica(List<Contacto> contactos, Direccion direccion, Documento documento,
            String razonSocial, List<PersonaHumana> representantes, TipoJuridico tipo, String rubro) {
        super(contactos, direccion, documento);
        this.razonSocial = razonSocial;
        this.representantes = representantes;
        this.tipo = tipo;
        this.rubro = rubro;
    }

    public String getRazonSocial() {
        return this.razonSocial;
    }

    public void setRazonSocial(String razonSocial) {
        this.razonSocial = razonSocial;
    }

    public List<PersonaHumana> getRepresentantes() {
        return this.representantes;
    }

    public void setRepresentantes(List<PersonaHumana> representantes) {
        this.representantes = representantes;
    }

    public TipoJuridico getTipo() {
        return this.tipo;
    }

    public void setTipo(TipoJuridico tipo) {
        this.tipo = tipo;
    }

    public String getRubro() {
        return this.rubro;
    }

    public void setRubro(String rubro) {
        this.rubro = rubro;
    }

    public void agregarRepresentante(PersonaHumana representante) {
        this.representantes.add(representante);
    }

    public void eliminarRepresentante(PersonaHumana representante) {
        this.representantes.remove(representante);
    }
}