package com.donatrack.incentivos.misiones.dominio;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import com.donatrack.incentivos.donaciones.dominio.HistorialDonaciones;

@Entity
@Table(
    name = "mision_asignada",
    uniqueConstraints = @UniqueConstraint(columnNames = {"id_mision", "id_persona"})
)
public class MisionAsignada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_mision_asignada")
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_mision", nullable = false)
    private Mision mision;

    // null mientras es la misión actual del perfil.
    @Column(name = "fecha_completada")
    private LocalDateTime fechaCompletada;

    @Column(name = "progreso", nullable = false)
    private int progreso;

    /** Requerido por JPA. */
    protected MisionAsignada() {
    }

    public MisionAsignada(Mision mision, int progreso, LocalDateTime fechaCompletada) {
        this.mision = mision;
        this.progreso = progreso;
        this.fechaCompletada = fechaCompletada;
    }

    public Mision getMision() {
        return mision;
    }

    public void setMision(Mision mision) {
        this.mision = mision;
    }

    public LocalDateTime getFechaCompletada() {
        return fechaCompletada;
    }

    public void setFechaCompletada(LocalDateTime fechaCompletada) {
        this.fechaCompletada = fechaCompletada;
    }

    public int getProgreso() {
        return progreso;
    }

    public void setProgreso(int progreso) {
        this.progreso = progreso;
    }

    public int medirProgreso(HistorialDonaciones historial) {
        this.progreso = mision.medirProgreso(historial, this);
        return this.progreso;
    }

    public Insignia obtenerInsignia() {
        return mision.getInsignia();
    }

    public void completar() {
        this.fechaCompletada = LocalDateTime.now();
    }

    public boolean verificarPerdidaProgreso() {
        return this.progreso == 0;
    }
}
