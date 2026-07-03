package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;

public class Donacion {
    private Donante donante;
    private PersonaHumana representante;
    private PersonaHumana admin;
    private String descripcion;
    private List<Bien> bienes;
    private List<DonacionIndependiente> segmentaciones;

    public Donacion(
        Donante donante,
        PersonaHumana representante,
        PersonaHumana admin,
        String descripcion,
        List<Bien> bienes,
        List<DonacionIndependiente> segmentaciones
    ) {
        this.donante = donante;
        this.representante = representante;
        this.admin = admin;
        this.descripcion = descripcion;
        this.bienes = bienes != null ? bienes : new ArrayList<>();
        this.segmentaciones = segmentaciones != null ? segmentaciones : new ArrayList<>();
    }

    public Donacion() {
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

    public PersonaHumana getAdmin() {
        return this.admin;
    }

    public void setAdmin(PersonaHumana admin) {
        this.admin = admin;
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

    public void segmentar() {
        this.segmentaciones = new ArrayList<>();

        for (Bien bien : this.bienes) {
            var criterioBien = bien.obtenerCriterioSegmentacion();
            CriterioSegmentacion criterio = new CriterioSegmentacion(
                criterioBien.getSubcategoria(),
                criterioBien.getFechaVencimiento(),
                criterioBien.getUsado()
            );
            DonacionIndependiente segmentoExistente = null;

            for (DonacionIndependiente segmento : this.segmentaciones) {
                if (segmento.getCriterio().coincideCon(criterio)) {
                    segmentoExistente = segmento;
                    break;
                }
            }

            if (segmentoExistente == null) {
                List<Bien> bienesSegmento = new ArrayList<>();
                bienesSegmento.add(bien);

                DonacionIndependiente nuevoSegmento = new DonacionIndependiente(
                    this.segmentaciones.size() + 1,
                    bienesSegmento,
                    this,
                    criterio,
                    LocalDate.now(),
                    null,
                    new ArrayList<>()
                );
                this.segmentaciones.add(nuevoSegmento);
            } else {
                segmentoExistente.getBienes().add(bien);
            }
        }
    }

    public List<DonacionIndependiente> obtenerSegmentosNecesitados(Necesidad necesidad) {
        List<DonacionIndependiente> segmentosNecesitados = new ArrayList<>();

        for (DonacionIndependiente segmento : this.segmentaciones) {
            if (!segmento.asignado()
                && segmento.getCriterio().getSubcategoria().getNombre().equals(necesidad.getSubcategoria().getNombre())) {
                segmentosNecesitados.add(segmento);
            }
        }

        return segmentosNecesitados;
    }
}
