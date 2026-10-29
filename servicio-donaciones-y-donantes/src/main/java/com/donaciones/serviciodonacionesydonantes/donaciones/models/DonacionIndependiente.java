package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienUsable;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

import jakarta.persistence.CascadeType;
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
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/** Tabla {@code donaciones.donacion_independiente}. El id lo genera la base. */
@Entity
@Table(name = "donacion_independiente")
public class DonacionIndependiente {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_donacion_independiente")
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_donacion", nullable = false)
    private Donacion donacion;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_subcategoria", nullable = false)
    private Subcategoria subcategoria;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "estado_actual", nullable = false)
    private TipoEstadoDonacion tipoEstadoDonacion;

    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;

    @Column(name = "usado")
    private Boolean usado;

    @Column(name = "fecha_ultima_modificacion")
    private LocalDate fechaUltimaModificacion;

    @OneToMany(mappedBy = "donacionIndependiente", cascade = { CascadeType.PERSIST, CascadeType.MERGE }, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<Bien> bienes = new ArrayList<>();

    /** Solo el último estado. Las filas anteriores viven en {@code historial_estado_donacion}. */
    @Transient
    private EstadoDonacion estado;

    /** Requerido por JPA. */
    protected DonacionIndependiente() {
    }

    public DonacionIndependiente(UUID id, List<Bien> bienes, Donacion donacion) {
        this.id = id;
        this.donacion = donacion;
        if (bienes != null) {
            bienes.forEach(this::agregarBien);
        }
        LocalDate fechaInicial = donacion != null && donacion.getFecha() != null
            ? donacion.getFecha()
            : LocalDate.now();
        agregarEstado(new EnDeposito(fechaInicial.atStartOfDay()));
        registrarModificacion();
    }

    public UUID getId() {
        return this.id;
    }

    public List<Bien> getBienes() {
        return this.bienes;
    }

    public void setBienes(List<Bien> bienes) {
        this.bienes.clear();
        if (bienes != null) {
            bienes.forEach(this::agregarBien);
        }
        if (!this.bienes.isEmpty()) {
            copiarDatosDelBien(this.bienes.get(0));
        }
        registrarModificacion();
    }

    public void agregarBien(Bien bien) {
        bien.asignarDonacionIndependiente(this);
        if (!this.bienes.contains(bien)) {
            this.bienes.add(bien);
        }
        if (this.subcategoria == null) {
            copiarDatosDelBien(bien);
        }
        registrarModificacion();
    }

    /** Copia subcategoría, vencimiento y usado del bien de referencia del segmento. */
    public void copiarDatosDelBien(Bien bien) {
        this.subcategoria = bien.getSubCategoria();
        this.fechaVencimiento = bien instanceof BienPerecedero perecedero
            ? perecedero.getFechaVencimiento()
            : null;
        this.usado = bien instanceof BienUsable usable ? usable.getUsado() : null;
    }

    public Donacion getDonacion() {
        return this.donacion;
    }

    public void setDonacion(Donacion donacion) {
        this.donacion = donacion;
    }

    public Subcategoria getSubcategoria() {
        return this.subcategoria;
    }

    public LocalDate getFechaVencimiento() {
        return this.fechaVencimiento;
    }

    public Boolean getUsado() {
        return this.usado;
    }

    public LocalDate getFechaUltimaModificacion() {
        return this.fechaUltimaModificacion;
    }

    /** La fecha vive en {@link Donacion}; se expone acá solo por comodidad. */
    public LocalDate getFecha() {
        return this.donacion == null ? null : this.donacion.getFecha();
    }

    public TipoEstadoDonacion getTipoEstadoDonacion() {
        return this.tipoEstadoDonacion;
    }

    public float cantidadTotal() {
        return (float) bienes.stream().mapToDouble(bien -> bien.getCantidad()).sum();
    }

    public EstadoDonacion estadoActual() {
        return this.estado;
    }

    public boolean asignado() {
        return this.estadoActual() instanceof Asignado;
    }

    /** Lo usa el repositorio al leer: la fila ya está en la base, no se vuelve a insertar. */
    public void adoptarEstadoPersistido(EstadoDonacion estado) {
        this.estado = estado;
    }

    EstadoDonacion agregarEstado(EstadoDonacion nuevoEstado) {
        nuevoEstado.asignarDonacion(this);
        if (this.estado != null) {
            nuevoEstado.asegurarPosteriorA(this.estado.getFechaCambio());
        }
        this.estado = nuevoEstado;
        this.tipoEstadoDonacion = tipoDe(nuevoEstado);
        registrarModificacion();
        return nuevoEstado;
    }

    private TipoEstadoDonacion tipoDe(EstadoDonacion estado) {
        if (estado instanceof EnDeposito) {
            return TipoEstadoDonacion.EN_DEPOSITO;
        }
        if (estado instanceof Asignado) {
            return TipoEstadoDonacion.ASIGNADO;
        }
        if (estado instanceof ListoParaEntregar) {
            return TipoEstadoDonacion.LISTO_PARA_ENTREGAR;
        }
        if (estado instanceof EnTraslado) {
            return TipoEstadoDonacion.EN_TRASLADO;
        }
        if (estado instanceof Entregado) {
            return TipoEstadoDonacion.ENTREGADO;
        }
        if (estado instanceof EntregaFallida) {
            return TipoEstadoDonacion.ENTREGA_FALLIDA;
        }
        if (estado instanceof Vencido) {
            return TipoEstadoDonacion.VENCIDO;
        }
        throw new IllegalArgumentException("Estado de donación no reconocido");
    }

    private void registrarModificacion() {
        this.fechaUltimaModificacion = LocalDate.now();
    }
}
