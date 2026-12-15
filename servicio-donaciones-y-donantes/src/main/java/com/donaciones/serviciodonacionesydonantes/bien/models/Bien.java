package com.donaciones.serviciodonacionesydonantes.bien.models;

import java.time.LocalDate;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;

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
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;

import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Tabla {@code donaciones.bien}. Perecedero y usable comparten la fila.
 * La columna {@code tipo} la escribe Hibernate según la subclase; no es un atributo del dominio.
 */
@Entity
@Table(name = "bien")
@Inheritance(strategy = InheritanceType.SINGLE_TABLE)
@DiscriminatorColumn(name = "tipo", discriminatorType = DiscriminatorType.STRING, length = 20)
public abstract class Bien {

    /**
     * El bien que corresponde a la subcategoría: lo que pide (vencimiento, estado nuevo/usado o ninguno) lo decide la
     * subcategoría. Sin el dato que pide, la solicitud es inválida; el dato que no pide se ignora.
     */
    public static Bien para(Subcategoria subcategoria, String descripcion, Float cantidad, LocalDate vencimiento, Boolean usado) {
        return switch (subcategoria.getDatoRequerido()) {
            case VENCIMIENTO -> {
                if (vencimiento == null) {
                    throw new SolicitudInvalidaException("Los bienes de " + subcategoria.getNombre() + " necesitan fecha de vencimiento");
                }
                yield new BienPerecedero(subcategoria, descripcion, cantidad, null, vencimiento);
            }
            case ESTADO -> {
                if (usado == null) {
                    throw new SolicitudInvalidaException("Indicá si los bienes de " + subcategoria.getNombre() + " son nuevos o usados");
                }
                yield new BienUsable(subcategoria, descripcion, cantidad, null, usado);
            }
            case NINGUNO -> new BienUsable(subcategoria, descripcion, cantidad, null, null);
        };
    }


    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_bien")
    private UUID id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_subcategoria", nullable = false)
    private Subcategoria subCategoria;

    /** Dueño de la FK. No se llama getX() para no serializar el ciclo con el segmento. */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_donacion_independiente")
    private DonacionIndependiente donacionIndependiente;

    @Column(name = "descripcion", length = 50)
    private String descripcion;

    @Column(name = "cantidad", columnDefinition = "numeric")
    private Float cantidad;

    @Column(name = "ruta_foto", length = 255)
    private String rutaFoto;

    @Column(name = "peso", columnDefinition = "numeric")
    private Float peso;

    @Column(name = "altura", columnDefinition = "numeric")
    private Float altura;

    @Column(name = "volumen", columnDefinition = "numeric")
    private Float volumen;

    /** Requerido por JPA. */
    protected Bien() {
    }

    protected Bien(Subcategoria subCategoria, String descripcion, Float cantidad, String rutaFoto) {
        this(subCategoria, descripcion, cantidad, rutaFoto, null, null, null);
    }

    protected Bien(
        Subcategoria subCategoria,
        String descripcion,
        Float cantidad,
        String rutaFoto,
        Float peso,
        Float altura,
        Float volumen
    ) {
        this.subCategoria = subCategoria;
        this.descripcion = descripcion;
        setCantidad(cantidad);
        this.rutaFoto = rutaFoto;
        this.peso = peso;
        this.altura = altura;
        this.volumen = volumen;
    }

    public UUID getId() {
        return this.id;
    }

    public boolean compararCon(Bien bien) {
        if (bien == null || this.subCategoria == null) {
            return false;
        }

        return this.subCategoria.compararCon(bien.subCategoria);
    }

    public Subcategoria getSubCategoria() {
        return subCategoria;
    }

    public void setSubCategoria(Subcategoria subCategoria) {
        this.subCategoria = subCategoria;
    }

    public DonacionIndependiente entidadDonacionIndependiente() {
        return this.donacionIndependiente;
    }

    public void asignarDonacionIndependiente(DonacionIndependiente donacionIndependiente) {
        this.donacionIndependiente = donacionIndependiente;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Float getCantidad() {
        return cantidad;
    }

    public void setCantidad(Float cantidad) {
        if (cantidad == null || this.subCategoria == null || this.subCategoria.getUnidadMedida() == null
                || !this.subCategoria.getUnidadMedida().admiteCantidad(cantidad)) {
            throw new IllegalArgumentException("La cantidad debe ser positiva y entera para la unidad UNIDAD");
        }
        this.cantidad = cantidad;
    }

    public String getRutaFoto() {
        return rutaFoto;
    }

    public void setRutaFoto(String rutaFoto) {
        this.rutaFoto = rutaFoto;
    }

    public Float getPeso() {
        return peso;
    }

    public void setPeso(Float peso) {
        this.peso = peso;
    }

    public Float getAltura() {
        return altura;
    }

    public void setAltura(Float altura) {
        this.altura = altura;
    }

    public Float getVolumen() {
        return volumen;
    }

    public void setVolumen(Float volumen) {
        this.volumen = volumen;
    }
}
