package com.donaciones.serviciodonacionesydonantes.entidad.models;

import java.time.LocalDate;
import java.util.UUID;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/** Tabla {@code donaciones.entidad_beneficiaria}: una entidad por persona jurídica (id_persona_juridica UNIQUE). */
@Entity
@Table(name = "entidad_beneficiaria")
public class EntidadBeneficiaria {
    @Id
    @Column(name = "id_entidad_beneficiaria")
    private UUID id;

    // La persona jurídica se guarda antes (en el repositorio), por eso no hay cascade.
    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_persona_juridica", nullable = false, unique = true)
    private PersonaJuridica personaJuridica;

    @Transient
    private List<Necesidad> necesidades;

    // Baja lógica: deja de listarse y sus necesidades no participan de la asignación. Lo ya asignado sigue su curso.
    @Column(name = "fecha_baja")
    private LocalDate fechaBaja;

    /** Requerido por JPA. */
    protected EntidadBeneficiaria() {
        this.necesidades = new ArrayList<>();
    }

    public EntidadBeneficiaria(PersonaJuridica personaJuridica, List<Necesidad> necesidades) {
        this.id = UUID.randomUUID();
        this.personaJuridica = personaJuridica;
        this.necesidades = necesidades != null ? necesidades : new ArrayList<>();
    }

    public LocalDate getFechaBaja() {
        return this.fechaBaja;
    }

    public boolean estaDadaDeBaja() {
        return this.fechaBaja != null;
    }

    public void darDeBaja() {
        this.fechaBaja = LocalDate.now();
    }

    /** Deshace la baja lógica. */
    public void reactivar() {
        this.fechaBaja = null;
    }

    public UUID getId() {
        return this.id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public PersonaJuridica getPersonaJuridica() {
        return this.personaJuridica;
    }

    public void setPersonaJuridica(PersonaJuridica personaJuridica) {
        this.personaJuridica = personaJuridica;
    }

    public boolean notificar(NotificacionClient notificador, String mensaje) {
        return this.personaJuridica.notificar(notificador, mensaje);
    }

    public List<Necesidad> getNecesidades() {
        return this.necesidades;
    }

    public void setNecesidades(List<Necesidad> necesidades) {
        this.necesidades = necesidades;
    }

    public void agregarNecesidad(Necesidad necesidad){
        necesidad.asignarEntidad(this);
        this.necesidades.add(necesidad);
    }

    public List<Necesidad> obtenerNecesidadesInsatisfechas() {
        List<Necesidad> necesidadesInsatisfechas = new ArrayList<>();
        
        for (Necesidad necesidad : this.necesidades) {
            if (necesidad.isActiva() && !necesidad.estaSatisfecha()) {
                necesidadesInsatisfechas.add(necesidad);
            }
        }
        
        return necesidadesInsatisfechas;
    }

    /** Igualdad por id: la misma entidad leída dos veces de la base son instancias distintas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof EntidadBeneficiaria otra)) return false;
        return id != null && id.equals(otra.id);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
