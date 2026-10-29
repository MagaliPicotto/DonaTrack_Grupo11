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
    private EstadoDonacionTipo estadoActualTipo;

    @Column(name = "fecha_vencimiento")
    private LocalDate fechaVencimiento;

    @Column(name = "usado")
    private Boolean usado;

    /** Todavía no hay usuarios administradores. */
    @Transient
    private String usuarioUltimaModificacion;

    /** El objeto de estado vive en memoria; las filas anteriores quedan en el historial. */
    @Transient
    private EstadoDonacion estado;

    @Transient
    private final List<EstadoDonacion> estadosPendientes = new ArrayList<>();

    @OneToMany(mappedBy = "donacionIndependiente", cascade = { CascadeType.PERSIST, CascadeType.MERGE }, fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<Bien> bienes = new ArrayList<>();

    /** Requerido por JPA. */
    protected DonacionIndependiente() {
    }

    public DonacionIndependiente(
        UUID id,
        List<Bien> bienes,
        Donacion donacion,
        String usuarioUltimaModificacion,
        List<EstadoDonacion> historialEstados
    ) {
        this.id = id;
        this.donacion = donacion;
        this.usuarioUltimaModificacion = usuarioUltimaModificacion;
        if (bienes != null) {
            bienes.forEach(this::agregarBien);
        }
        if (!this.bienes.isEmpty()) {
            copiarDatosDelBien(this.bienes.get(0));
        }
        if (historialEstados != null && !historialEstados.isEmpty()) {
            historialEstados.forEach(this::agregarEstado);
        } else {
            LocalDate fechaInicial = donacion != null && donacion.getFecha() != null
                ? donacion.getFecha()
                : LocalDate.now();
            agregarEstado(new EnDeposito(fechaInicial.atStartOfDay()));
        }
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
    }

    public void agregarBien(Bien bien) {
        bien.asignarDonacionIndependiente(this);
        if (!this.bienes.contains(bien)) {
            this.bienes.add(bien);
        }
        if (this.subcategoria == null) {
            copiarDatosDelBien(bien);
        }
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

    /** La fecha vive en {@link Donacion}; se expone acá solo por comodidad. */
    public LocalDate getFecha() {
        return this.donacion == null ? null : this.donacion.getFecha();
    }

    public String getUsuarioUltimaModificacion() {
        return this.usuarioUltimaModificacion;
    }

    public void setUsuarioUltimaModificacion(String usuarioUltimaModificacion) {
        this.usuarioUltimaModificacion = usuarioUltimaModificacion;
    }

    public EstadoDonacionTipo tipoEstadoActual() {
        return this.estadoActualTipo;
    }

    /** Lo usa el repositorio al leer: la fila ya está en la base, no se vuelve a insertar. */
    public void adoptarEstadoPersistido(EstadoDonacion estado) {
        this.estado = estado;
    }

    public List<EstadoDonacion> estadosPorPersistir() {
        return this.estadosPendientes;
    }

    public void estadosPersistidos() {
        this.estadosPendientes.clear();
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

    EstadoDonacion agregarEstado(EstadoDonacion nuevoEstado) {
        nuevoEstado.asignarDonacion(this);
        this.estado = nuevoEstado;
        this.estadoActualTipo = EstadoDonacionTipo.desde(nuevoEstado);
        this.estadosPendientes.add(nuevoEstado);
        return nuevoEstado;
    }
}
