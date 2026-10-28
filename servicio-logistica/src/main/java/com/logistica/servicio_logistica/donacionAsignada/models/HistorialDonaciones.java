package com.logistica.servicio_logistica.donacionAsignada.models;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "historial_donaciones")
public class HistorialDonaciones {

    @Id
    private String id;

    @Field("fecha")
    private LocalDate fecha;

    @Field("donaciones")
    private List<DonacionAsignada> donaciones;

    // Constructor vacío requerido por Spring Data MongoDB
    public HistorialDonaciones() {
    }

    public HistorialDonaciones(List<DonacionAsignada> donaciones) {
        this.fecha = LocalDate.now();
        this.donaciones = donaciones;
    }

    public String getId() { return id; }
        public LocalDate getFecha() {
            return fecha;
        }

        public List<DonacionAsignada> getDonaciones() {
            return donaciones;
        }
    }
