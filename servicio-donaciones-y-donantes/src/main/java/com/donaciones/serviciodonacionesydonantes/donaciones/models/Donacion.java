package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.util.UUID;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;

public class Donacion {
    private UUID id;
    private LocalDate fecha;
    private Donante donante;
    private PersonaHumana representante;
    private String descripcion;
    private List<Bien> bienes;
    private List<DonacionIndependiente> segmentaciones;

    public Donacion(
        Donante donante,
        PersonaHumana representante,
        String descripcion,
        List<Bien> bienes,
        List<DonacionIndependiente> segmentaciones
    ) {
        this.id = UUID.randomUUID();
        this.fecha = LocalDate.now();
        this.donante = donante;
        this.representante = representante;
        this.descripcion = descripcion;
        this.bienes = bienes != null ? bienes : new ArrayList<>();
        this.segmentaciones = segmentaciones != null ? segmentaciones : new ArrayList<>();
    }

    public UUID getId() {
        return this.id;
    }

    public void setId(UUID id) {
        this.id = id;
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

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public List<Bien> getBienes() {
        return this.bienes;
    }

    public void setBienes(List<Bien> bienes) {
        this.bienes = bienes;
    }

    public List<DonacionIndependiente> getSegmentaciones() {
        return this.segmentaciones;
    }

    public void setSegmentaciones(List<DonacionIndependiente> segmentaciones) {
        this.segmentaciones = segmentaciones;
    }

    public void segmentarDonacion() {
        this.segmentaciones = new ArrayList<>();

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
                    this,
                    null,
                    new ArrayList<>()
                );
                this.segmentaciones.add(nuevoSegmento);
            } else {
                segmentoExistente.getBienes().add(bien);
            }
        }
    }
}
