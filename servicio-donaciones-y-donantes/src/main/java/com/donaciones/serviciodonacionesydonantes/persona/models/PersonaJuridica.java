package com.donaciones.serviciodonacionesydonantes.persona.models;

import java.util.ArrayList;
import java.util.List;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

/** Tabla {@code donaciones.persona_juridica} (PK/FK {@code id_persona}). */
@Entity
@Table(name = "persona_juridica")
@PrimaryKeyJoinColumn(name = "id_persona")
public class PersonaJuridica extends Persona {

    @Column(name = "razon_social")
    private String razonSocial;

    // El script tiene una única columna "representante"; el dominio maneja una lista de personas humanas,
    // así que se modela con una tabla intermedia (persona_juridica_representante).
    @ManyToMany(cascade = { CascadeType.PERSIST, CascadeType.MERGE }, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    @JoinTable(
            name = "persona_juridica_representante",
            joinColumns = @JoinColumn(name = "id_persona_juridica"),
            inverseJoinColumns = @JoinColumn(name = "id_persona_humana"))
    private List<PersonaHumana> representantes = new ArrayList<>();

    // No existe en el script: columna nueva (tipo_juridico_enum).
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "tipo_juridico")
    private TipoJuridico tipo;

    @Column(name = "rubro")
    private String rubro;

    /** Requerido por JPA. */
    protected PersonaJuridica() {
    }

    public PersonaJuridica(List<Contacto> contactos, Direccion direccion, Documento documento,
            String razonSocial, List<PersonaHumana> representantes, TipoJuridico tipo, String rubro) {
        super(TipoPersona.JURIDICA, contactos, direccion, documento);
        this.razonSocial = razonSocial;
        setRepresentantes(representantes);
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

    /** Reemplaza el contenido de la lista (Hibernate necesita conservar la colección que gestiona). */
    public void setRepresentantes(List<PersonaHumana> representantes) {
        List<PersonaHumana> nuevos = representantes == null ? new ArrayList<>() : new ArrayList<>(representantes);
        this.representantes.clear();
        this.representantes.addAll(nuevos);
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
