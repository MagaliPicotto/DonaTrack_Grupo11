package com.donaciones.serviciodonacionesydonantes.persona.models;

import java.util.UUID;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/**
 * Tabla {@code comun.direccion}. En la base la ubicación está normalizada
 * (pais → provincia → ciudad); el dominio sigue exponiendo ciudad/provincia/país como texto.
 */
@Entity
@Table(name = "direccion", schema = "comun")
public class Direccion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_direccion")
    private UUID id;

    @Schema(example = "Av. Corrientes")
    @Column(name = "calle")
    private String calle;

    @Schema(example = "1234")
    @Column(name = "numero")
    private Integer numero;

    @Schema(example = "3A")
    @Column(name = "departamento")
    private String departamento;

    @Schema(example = "C1043")
    @Column(name = "codigo_postal")
    private String codigoPostal;

    // El catálogo (pais/provincia/ciudad) se precarga a mano: nunca se crea desde acá. Al guardar,
    // UbicacionResolver reemplaza la ciudad armada con texto por la fila real del catálogo.
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_ciudad", nullable = false)
    private Ciudad ciudad;

    /** Requerido por JPA. */
    protected Direccion() {
    }

    public Direccion(String calle) {
        this(calle, 0, "Sin ciudad", "Sin provincia", "Sin pais", null, null);
    }

    public Direccion(String calle, int numero, String ciudad, String provincia, String pais, String departamento, String codigoPostal) {
        this.calle = calle;
        this.numero = numero;
        this.ciudad = construirCiudad(ciudad, provincia, pais);
        this.departamento = departamento;
        this.codigoPostal = codigoPostal;
    }

    /**
     * Arma la cadena ciudad → provincia → país a partir de los nombres. Si no hay ninguno devuelve null;
     * si falta alguno intermedio, ese nivel queda sin nombre. Así los setters (que Jackson invoca en el
     * orden del JSON) dan el mismo resultado sin importar el orden.
     */
    private static Ciudad construirCiudad(String ciudad, String provincia, String pais) {
        if (ciudad == null && provincia == null && pais == null) {
            return null;
        }
        Pais paisEntidad = pais == null ? null : new Pais(pais);
        Provincia provinciaEntidad = (provincia == null && paisEntidad == null) ? null : new Provincia(provincia, paisEntidad);
        return new Ciudad(ciudad, provinciaEntidad);
    }

    public UUID getId() {
        return this.id;
    }

    /**
     * Fila de catálogo asociada (null si todavía no se resolvió). No se llama getX() a propósito:
     * así Jackson no la serializa en las respuestas.
     */
    public Ciudad entidadCiudad() {
        return this.ciudad;
    }

    /** Usado por UbicacionResolver para enlazar la ciudad real del catálogo. */
    public void asignarCiudad(Ciudad ciudad) {
        this.ciudad = ciudad;
    }

    public String getCalle() {
        return this.calle;
    }

    public void setCalle(String calle) {
        this.calle = calle;
    }

    public int getNumero() {
        return this.numero == null ? 0 : this.numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public String getCiudad() {
        return this.ciudad == null ? null : this.ciudad.getNombre();
    }

    public void setCiudad(String ciudad) {
        this.ciudad = construirCiudad(ciudad, getProvincia(), getPais());
    }

    public String getProvincia() {
        if (this.ciudad == null || this.ciudad.getProvincia() == null) {
            return null;
        }
        return this.ciudad.getProvincia().getNombre();
    }

    public void setProvincia(String provincia) {
        this.ciudad = construirCiudad(getCiudad(), provincia, getPais());
    }

    public String getPais() {
        if (this.ciudad == null || this.ciudad.getProvincia() == null || this.ciudad.getProvincia().getPais() == null) {
            return null;
        }
        return this.ciudad.getProvincia().getPais().getNombre();
    }

    public void setPais(String pais) {
        this.ciudad = construirCiudad(getCiudad(), getProvincia(), pais);
    }

    public String getDepartamento() {
        return this.departamento;
    }

    public void setDepartamento(String departamento) {
        this.departamento = departamento;
    }

    public String getCodigoPostal() {
        return this.codigoPostal;
    }

    public void setCodigoPostal(String codigoPostal) {
        this.codigoPostal = codigoPostal;
    }
}
