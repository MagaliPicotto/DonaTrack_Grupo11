package com.donaciones.serviciodonacionesydonantes.asignacion.models;

import java.time.LocalDateTime;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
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

/** Tabla {@code donaciones.asignacion}. La entidad sale de la necesidad: el DER no la guarda acá. */
@Entity
@Table(name = "asignacion")
public class Asignacion {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_asignacion")
    private Integer id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_donacion_independiente", nullable = false)
    private DonacionIndependiente donacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "id_necesidad", nullable = false)
    private Necesidad necesidad;

    @Column(name = "fecha_asignacion", nullable = false)
    private LocalDateTime fecha;

    /** Requerido por JPA. No cambia el estado. */
    protected Asignacion() {
    }

    public Asignacion(DonacionIndependiente donacion, Necesidad necesidad) {
        this.donacion = donacion;
        this.necesidad = necesidad;
        this.fecha = LocalDateTime.now();
    }

    /** El repositorio cambia el objeto suelto por la referencia que ya está en la sesión. */
    public void reengancharReferencias(DonacionIndependiente donacion, Necesidad necesidad) {
        this.donacion = donacion;
        this.necesidad = necesidad;
    }

    /** Pasa la donación de depósito a asignada. Avisar y cargar logística lo hace {@code AvisadorAsignacion}. */
    public void marcarAsignada() {
        boolean enDeposito = this.donacion.getTipoEstadoDonacion() == TipoEstadoDonacion.EN_DEPOSITO
                || this.donacion.estadoActual() instanceof EnDeposito;
        if (!enDeposito) {
            throw new ConflictoException("La donación no está en depósito, no se puede asignar.");
        }
        new EnDeposito(LocalDateTime.now()).asignar(this.donacion);
    }

    public Integer getId() {
        return this.id;
    }

    public DonacionIndependiente getDonacion() {
        return this.donacion;
    }

    /** La entidad beneficiaria es la dueña de la necesidad. */
    public EntidadBeneficiaria getEntidad() {
        return this.necesidad == null ? null : this.necesidad.entidadBeneficiaria();
    }

    public LocalDateTime getFecha() {
        return this.fecha;
    }

    public Necesidad getNecesidad() {
        return this.necesidad;
    }
}
