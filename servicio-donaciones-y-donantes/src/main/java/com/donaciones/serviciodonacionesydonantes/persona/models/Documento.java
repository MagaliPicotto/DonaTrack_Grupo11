package com.donaciones.serviciodonacionesydonantes.persona.models;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

/** Columnas {@code tipo_documento} y {@code n_documento} de {@code donaciones.persona}. */
@Embeddable
public class Documento {

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "tipo_documento")
    private TipoDocumento tipo;

    @Column(name = "n_documento", unique = true)
    private String detalle;

    /** Requerido por JPA. */
    protected Documento() {
    }

    public Documento(TipoDocumento tipo, String detalle) {
        this.tipo = tipo;
        this.detalle = detalle;
    }

    public TipoDocumento getTipo() {
        return this.tipo;
    }

    public void setTipo(TipoDocumento tipo) {
        this.tipo = tipo;
    }

    public String getDetalle() {
        return this.detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }
}
