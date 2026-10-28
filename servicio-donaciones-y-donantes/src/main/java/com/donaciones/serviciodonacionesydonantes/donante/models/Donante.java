package com.donaciones.serviciodonacionesydonantes.donante.models;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

@Entity
@Table(name = "donante")
public class Donante {

    @Id
    @Column(name = "id_persona")
    private UUID id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @MapsId
    @JoinColumn(name = "id_persona")
    private Persona persona;

    @Column(name = "ultima_interaccion")
    private LocalDate ultimaInteraccion;

    @Column(name = "notificado_inactividad", nullable = false)
    private boolean notificadoPorInactividad;

    @Transient
    private List<Donacion> donaciones = new ArrayList<>();

    /** Requerido por JPA. */
    protected Donante() {}

    /**
     * Donante nuevo: su id es el de la persona y se asigna al guardarla (PK compartida), por eso queda en null.
     * La persona se define una sola vez, acá, y no se puede reemplazar: para cambiar sus datos se modifica la
     * propia persona.
     */
    public Donante(Persona persona) {
        this.persona = persona;
        this.ultimaInteraccion = LocalDate.now();
        this.notificadoPorInactividad = false;
    }

    public Donante(Persona persona, List<Donacion> donaciones, UUID id) {
        this.persona = persona;
        this.donaciones = donaciones != null ? donaciones : new ArrayList<>();
        this.ultimaInteraccion = LocalDate.now();
        this.notificadoPorInactividad = false;
        this.id = id != null ? id : UUID.randomUUID();
    }

    public Persona getPersona() {
        return this.persona;
    }

    /** Id del donante = id de su persona (PK compartida). */
    public UUID getId() {
        if (this.id == null && this.persona != null) {
            return this.persona.getId();
        }
        return this.id;
    }

    public List<Donacion> getDonaciones() {
        return this.donaciones;
    }

    public void setDonaciones(List<Donacion> donaciones) {
        this.donaciones = donaciones;
    }

    public void agregarDonacion(Donacion donacion) {
        this.donaciones.add(donacion);
        this.ultimaInteraccion = LocalDate.now();
        this.notificadoPorInactividad = false;
    }

    public boolean estaInactivoHace(int dias) {
        return ChronoUnit.DAYS.between(ultimaInteraccion, LocalDate.now()) >= dias;
    }

    public boolean debeNotificarInactividad(int dias) {
        return !this.donaciones.isEmpty() && estaInactivoHace(dias) && !this.notificadoPorInactividad;
    }

    public LocalDate getUltimaInteraccion() {
        return ultimaInteraccion;
    }

    public void setUltimaInteraccion(LocalDate ultimaInteraccion) {
        this.ultimaInteraccion = ultimaInteraccion;
    }

    public boolean isNotificadoPorInactividad() {
        return notificadoPorInactividad;
    }

    public void setNotificadoPorInactividad(boolean notificadoPorInactividad) {
        this.notificadoPorInactividad = notificadoPorInactividad;
    }
}
