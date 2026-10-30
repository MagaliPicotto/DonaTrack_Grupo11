package com.donaciones.serviciodonacionesydonantes.persona.models;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Tabla {@code comun.contacto}. Un contacto pertenece a una sola persona (1:N), por eso
 * {@code id_persona} y {@code es_predeterminado} son columnas del propio contacto.
 */
@Entity
@Table(name = "contacto", schema = "comun")
public class Contacto {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contacto")
    private Integer id;

    @Schema(example = "WHATSAPP")
    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "tipo")
    private TipoContacto tipo;

    @Schema(example = "+5491112345678")
    @Column(name = "detalle")
    private String detalle;

    @Schema(example = "false")
    @Column(name = "es_predeterminado")
    private boolean esPredeterminado;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_persona")
    private Persona persona;

    /** Requerido por JPA. */
    public Contacto() {
    }

    public Contacto(TipoContacto tipo, String detalle) {
        this(tipo, detalle, false);
    }

    public Contacto(TipoContacto tipo, String detalle, boolean esPredeterminado) {
        this.tipo = tipo;
        this.detalle = detalle;
        this.esPredeterminado = esPredeterminado;
    }

    public Integer getId() {
        return this.id;
    }

    public TipoContacto getTipo() {
        return this.tipo;
    }

    public void setTipo(TipoContacto tipo) {
        this.tipo = tipo;
    }

    public String getDetalle() {
        return this.detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public boolean esPredeterminado() {
        return this.esPredeterminado;
    }

    public void setEsPredeterminado(boolean esPredeterminado) {
        this.esPredeterminado = esPredeterminado;
    }

    public void toggleEsPredeterminado() {
        this.esPredeterminado = !this.esPredeterminado;
    }

    /** La mantiene {@link Persona} al agregar/quitar contactos. */
    void setPersona(Persona persona) {
        this.persona = persona;
    }
}
