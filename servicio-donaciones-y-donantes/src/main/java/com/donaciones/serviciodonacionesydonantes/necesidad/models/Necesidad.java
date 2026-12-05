package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;
import java.util.Objects;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorColumn;
import jakarta.persistence.DiscriminatorType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/**
 * Tabla {@code donaciones.necesidad}. Recurrente y extraordinaria tienen su propia tabla (herencia JOINED).
 * La columna {@code tipo} la escribe Hibernate según la subclase; no es un atributo del dominio.
 */
@Entity
@Table(name = "necesidad")
@Inheritance(strategy = InheritanceType.JOINED)
@DiscriminatorColumn(name = "tipo", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class Necesidad {
    // El id lo asigna el dominio (UUID), no la base: por eso se guarda con merge.
    @Id
    @Column(name = "id_necesidad")
    protected UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_subcategoria", nullable = false)
    protected Subcategoria subcategoria;

    /** Dueño de la FK. No se llama getX() para no serializar el ciclo con la entidad. */
    @JsonIgnore
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_entidad_beneficiaria", nullable = false)
    protected EntidadBeneficiaria entidad;

    @Column(name = "descripcion", length = 50)
    protected String descripcion;

    /** Baja lógica: una necesidad dada de baja (inactiva) conserva su historial y se puede reactivar. */
    @Column(name = "fecha_baja")
    protected LocalDate fechaBaja;

    /** Cuándo la cargó la entidad (para listarlas de la última a la primera). Null en las cargadas antes de guardarla. */
    @Column(name = "fecha_alta")
    protected java.time.LocalDateTime fechaAlta;

    // Lo cubierto no se guarda en la necesidad: se calcula consultando sus asignaciones.
    // No se persiste: el repositorio lo vuelve a enganchar cada vez que lee la necesidad.
    @Transient
    @JsonIgnore
    protected GestorAsignacion gestorAsignacion;

    /** Requerido por JPA. */
    protected Necesidad() {
    }

    public Necesidad(UUID id, Subcategoria subcategoria, String descripcion, GestorAsignacion gestorAsignacion) {
        this.id = id;
        this.subcategoria = subcategoria;
        this.descripcion = descripcion;
        this.gestorAsignacion = gestorAsignacion;
        this.fechaAlta = java.time.LocalDateTime.now();
    }

    public UUID getId() {
        return this.id;
    }

    public Subcategoria getSubcategoria() {
        return this.subcategoria;
    }

    public String getDescripcion() {
        return this.descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    /** Activa = no dada de baja. */
    public boolean isActiva() {
        return this.fechaBaja == null;
    }

    public LocalDate getFechaBaja() {
        return this.fechaBaja;
    }

    public java.time.LocalDateTime getFechaAlta() {
        return this.fechaAlta;
    }

    public void desactivar() {
        this.fechaBaja = LocalDate.now();
    }

    protected void activar() {
        this.fechaBaja = null;
    }

    public abstract void reactivar();

    public abstract float getCantidadSolicitada();

    public abstract float cantidadCubierta();

    public abstract boolean estaSatisfecha();

    /** Activa y vigente en la fecha dada: puede recibir una donación. */
    public abstract boolean esElegible(LocalDate hoy);

    /** Entidad dueña de la necesidad (la fija {@code EntidadBeneficiaria.agregarNecesidad}). */
    public EntidadBeneficiaria entidadBeneficiaria() {
        return this.entidad;
    }

    public void asignarEntidad(EntidadBeneficiaria entidad) {
        this.entidad = entidad;
    }

    /** Lo usa el repositorio al leer de la base, donde el gestor no viaja en la fila. */
    public void vincularGestorAsignacion(GestorAsignacion gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    /** Copia a las columnas guardadas lo que hoy está cubierto. La cobertura "viva" sigue saliendo de las asignaciones. */
    public void sincronizarCobertura() {
    }

    /** Suma lo asignado a esta necesidad; desde/hasta (inclusivos) pueden ser null para no acotar. */
    protected float cantidadAsignada(LocalDate desde, LocalDate hasta) {
        return this.gestorAsignacion.cantidadAsignada(this, desde, hasta);
    }

    protected void validarCantidad(float cantidad) {
        if (this.subcategoria == null || this.subcategoria.getUnidadMedida() == null
                || !this.subcategoria.getUnidadMedida().admiteCantidad(cantidad)) {
            throw new SolicitudInvalidaException("La cantidad debe ser positiva y entera para la unidad UNIDAD");
        }
    }

    /** Igualdad por id: la misma necesidad leída dos veces de la base son instancias distintas. */
    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (!(o instanceof Necesidad otra)) return false;
        return id != null && id.equals(otra.getId());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(id);
    }
}
