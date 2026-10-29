package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.time.LocalDate;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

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

/** Tabla {@code donaciones.asignacion_posible}: una fila por donación y necesidad. */
@Entity
@Table(
    name = "asignacion_posible",
    uniqueConstraints = @UniqueConstraint(columnNames = { "id_donacion_independiente", "id_necesidad" })
)
public class AsignacionPosible {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_asignacion_posible")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_donacion_independiente", nullable = false)
    private DonacionIndependiente donacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_necesidad", nullable = false)
    private Necesidad necesidad;

    /** Requerido por JPA. */
    protected AsignacionPosible() {
    }

    public AsignacionPosible(DonacionIndependiente donacion, Necesidad necesidad) {
        this.donacion = donacion;
        this.necesidad = necesidad;
    }

    /** El repositorio cambia el objeto suelto por la referencia que ya está en la sesión. */
    public void reengancharReferencias(DonacionIndependiente donacion, Necesidad necesidad) {
        this.donacion = donacion;
        this.necesidad = necesidad;
    }

    /**
     * Arma la asignación realizada y pasa la donación a asignada. No la persiste
     * ni avisa: quien llama guarda y le pide al avisador que notifique.
     */
    public Asignacion asignar() {
        if (!this.necesidad.esElegible(LocalDate.now())) {
            String motivo = this.necesidad.isActiva() ? "no tiene un período vigente" : "está inactiva";
            throw new ConflictoException(
                "La necesidad " + this.necesidad.getId() + " ya no puede recibir donaciones: " + motivo + ".");
        }

        Asignacion realizada = new Asignacion(this.donacion, this.necesidad);
        realizada.marcarAsignada();
        return realizada;
    }

    public Integer getId() {
        return this.id;
    }

    public DonacionIndependiente getDonacion() {
        return this.donacion;
    }

    public Necesidad getNecesidad() {
        return this.necesidad;
    }

    /** La entidad beneficiaria es la dueña de la necesidad. */
    public EntidadBeneficiaria getEntidad() {
        return this.necesidad == null ? null : this.necesidad.entidadBeneficiaria();
    }
}
