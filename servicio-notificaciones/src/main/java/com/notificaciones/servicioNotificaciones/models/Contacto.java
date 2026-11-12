package com.notificaciones.servicioNotificaciones.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

// Un contacto se guarda una sola vez y lo comparten todas las notificaciones que se le mandan.
@Entity
@Table(name = "contacto", uniqueConstraints = @UniqueConstraint(columnNames = {"tipo_contacto", "detalle_contacto"}))
public class Contacto {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_contacto")
    private Long id;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_contacto", nullable = false, length = 20)
    private TipoContacto tipo;

    @Column(name = "detalle_contacto", nullable = false, length = 100)
    private String detalle;

    protected Contacto() {
    }

    public Contacto(String tipoContactoStr, String detalle) {
        this.tipo = obtenerTipoContacto(tipoContactoStr);
        this.detalle = detalle;
    }

    //Getters and Setters
    public Long getId() {
        return id;
    }

    public TipoContacto getTipo() {
        return tipo;
    }

    public void setTipo(TipoContacto tipo) {
        this.tipo = tipo;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    private TipoContacto obtenerTipoContacto(String tipoContactoStr) {
        if (tipoContactoStr == null || tipoContactoStr.isBlank()) {
            throw new IllegalArgumentException("El tipo de contacto es obligatorio (MAIL, SMS o WHATSAPP).");
        }
        if (tipoContactoStr.equalsIgnoreCase("mail")) {
            return TipoContacto.MAIL;
        } else if (tipoContactoStr.equalsIgnoreCase("sms")) {
            return TipoContacto.SMS;
        } else if (tipoContactoStr.equalsIgnoreCase("whatsapp")) {
            return TipoContacto.WHATSAPP;
        } else {
            throw new IllegalArgumentException("Tipo de contacto no válido: " + tipoContactoStr);
        }
    }
}
