package com.donaciones.serviciodonacionesydonantes.categoria.models;

import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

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
import jakarta.persistence.Table;

/**
 * Tabla {@code donaciones.subcategoria}. En la base pertenece a una categoría.
 * Quien la crea asigna la fila ya existente; el repositorio solo la reengancha al guardar.
 */
@Entity
@Table(name = "subcategoria")
public class Subcategoria {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_subcategoria")
    private Integer id;

    @Column(name = "nombre", length = 50, unique = true)
    private String nombre;

    @Enumerated(EnumType.STRING)
    @JdbcTypeCode(SqlTypes.NAMED_ENUM)
    @Column(name = "unidad_medida", nullable = false)
    private UnidadMedida unidadMedida;

    // La fila la asigna el gestor. Al guardar, el repositorio la reengancha a la sesión.
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_categoria", nullable = false)
    private Categoria categoria;

    /** Requerido por JPA. */
    protected Subcategoria() {
    }

    public Subcategoria(String nombre, UnidadMedida unidadMedida) {
        this.nombre = nombre;
        this.unidadMedida = unidadMedida;
    }

    public Integer getId() {
        return this.id;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public UnidadMedida getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(UnidadMedida unidadMedida) {
        this.unidadMedida = unidadMedida;
    }

    /** Nombre de la categoría. La fila de catálogo no se expone. */
    public String getCategoria() {
        return this.categoria == null ? null : this.categoria.getNombre();
    }

    /** Fila de catálogo asociada (null si todavía no se asignó). */
    public Categoria entidadCategoria() {
        return this.categoria;
    }

    /** Usado por el repositorio para enlazar la categoría real del catálogo. */
    public void asignarCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public boolean compararCon(Subcategoria otra) {
        if (otra == null) {
            return false;
        }

        boolean mismoNombre = this.nombre != null && this.nombre.equals(otra.nombre);
        boolean mismaUnidad = this.unidadMedida == otra.unidadMedida;

        return mismoNombre && mismaUnidad;
    }
}
