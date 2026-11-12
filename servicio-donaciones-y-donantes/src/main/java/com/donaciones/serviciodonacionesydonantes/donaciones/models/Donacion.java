package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.hibernate.annotations.Fetch;
import org.hibernate.annotations.FetchMode;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.fasterxml.jackson.annotation.JsonIgnore;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;

/** Tabla {@code donaciones.donacion}. El id lo genera la base. Los bienes cuelgan del segmento. */
@Entity
@Table(name = "donacion")
public class Donacion {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id_donacion")
    private UUID id;

    @Column(name = "fecha")
    private LocalDate fecha;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "id_donante", nullable = false)
    private Donante donante;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_representante")
    private PersonaHumana representante;

    @Column(name = "descripcion", length = 50)
    private String descripcion;

    // Baja lógica: sus donaciones independientes dejan de listarse y de asignarse. Solo se permite si todas
    // siguen en depósito (ver GestorDonaciones.darDeBajaDonacion).
    @Column(name = "fecha_baja")
    private LocalDate fechaBaja;

    /** Se parten en segmentos antes de persistir. El DER no los cuelga de esta tabla. */
    @Transient
    private List<Bien> bienes = new ArrayList<>();

    @OneToMany(mappedBy = "donacion", fetch = FetchType.EAGER)
    @Fetch(FetchMode.SUBSELECT)
    private List<DonacionIndependiente> segmentaciones = new ArrayList<>();

    /** Requerido por JPA. */
    protected Donacion() {
    }

    public Donacion(
        Donante donante,
        PersonaHumana representante,
        String descripcion,
        List<Bien> bienes,
        List<DonacionIndependiente> segmentaciones
    ) {
        this.fecha = LocalDate.now();
        this.donante = donante;
        this.representante = representante;
        this.descripcion = descripcion;
        if (bienes != null) {
            this.bienes.addAll(bienes);
        }
        if (segmentaciones != null) {
            segmentaciones.forEach(this::agregarSegmento);
        }
    }

    public UUID getId() {
        return this.id;
    }

    public LocalDate getFecha() {
        return this.fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public Donante getDonante() {
        return this.donante;
    }

    public void setDonante(Donante donante) {
        this.donante = donante;
    }

    public PersonaHumana getRepresentante() {
        return this.representante;
    }

    public void setRepresentante(PersonaHumana representante) {
        this.representante = representante;
    }

    public String getDescripcion() {
        return this.descripcion;
    }

    public LocalDate getFechaBaja() {
        return this.fechaBaja;
    }

    public boolean estaDadaDeBaja() {
        return this.fechaBaja != null;
    }

    public void darDeBaja(LocalDate fecha) {
        this.fechaBaja = fecha;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public List<Bien> getBienes() {
        return this.bienes;
    }

    public void setBienes(List<Bien> bienes) {
        this.bienes.clear();
        if (bienes != null) {
            this.bienes.addAll(bienes);
        }
    }

    // Cada segmento referencia a su donación: serializarlos desde acá arma un JSON infinito.
    @JsonIgnore
    public List<DonacionIndependiente> getSegmentaciones() {
        return this.segmentaciones;
    }

    public void setSegmentaciones(List<DonacionIndependiente> segmentaciones) {
        this.segmentaciones.clear();
        if (segmentaciones != null) {
            segmentaciones.forEach(this::agregarSegmento);
        }
    }

    private void agregarSegmento(DonacionIndependiente segmento) {
        segmento.setDonacion(this);
        if (!this.segmentaciones.contains(segmento)) {
            this.segmentaciones.add(segmento);
        }
    }

    public void segmentarDonacion() {
        this.segmentaciones.clear();

        for (Bien bien : this.bienes) {
            DonacionIndependiente segmentoExistente = null;

            for (DonacionIndependiente segmento : this.segmentaciones) {
                if (segmento.getBienes().get(0).compararCon(bien)) {
                    segmentoExistente = segmento;
                    break;
                }
            }

            if (segmentoExistente == null) {
                List<Bien> bienesSegmento = new ArrayList<>();
                bienesSegmento.add(bien);

                DonacionIndependiente nuevoSegmento = new DonacionIndependiente(
                    null,
                    bienesSegmento,
                    this
                );
                this.segmentaciones.add(nuevoSegmento);
            } else {
                segmentoExistente.agregarBien(bien);
            }
        }
    }
}
