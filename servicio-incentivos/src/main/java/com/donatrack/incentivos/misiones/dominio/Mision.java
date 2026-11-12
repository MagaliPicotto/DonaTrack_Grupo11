package com.donatrack.incentivos.misiones.dominio;

import java.util.List;
import java.util.Objects;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;

@Entity
@Table(name = "mision")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo_mision", discriminatorType = DiscriminatorType.STRING, length = 30)
public abstract class Mision {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mision")
    private Long id;

    @Column(name = "descripcion", nullable = false)
    private String descripcion;

    @ManyToOne(fetch = FetchType.EAGER, cascade = CascadeType.PERSIST)
    @JoinColumn(name = "id_insignia")
    private Insignia insignia;

    /** Requerido por JPA. */
    protected Mision() {
    }

    protected Mision(String descripcion, Insignia insignia) {
        this.descripcion = descripcion;
        this.insignia = insignia;
    }

    public Long getId() {
        return id;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Insignia getInsignia() {
        return insignia;
    }

    public void setInsignia(Insignia insignia) {
        this.insignia = insignia;
    }

    public abstract int objetivo();

    public abstract int medirProgreso(HistorialDonaciones historial, MisionAsignada misionAsignada);

    public boolean estaCompleta(HistorialDonaciones historial, MisionAsignada misionAsignada) {
        return medirProgreso(historial, misionAsignada) >= objetivo();
    }

    /** Avisos propios de esta misión al cambiar el progreso. Vacío si no hay nada que notificar. */
    public List<String> mensajesPorCambioDeProgreso(int progresoAnterior, int progresoNuevo) {
        return List.of();
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof Mision mision)) {
            return false;
        }
        return Objects.equals(descripcion, mision.descripcion);
    }

    @Override
    public int hashCode() {
        return Objects.hash(descripcion);
    }
}
