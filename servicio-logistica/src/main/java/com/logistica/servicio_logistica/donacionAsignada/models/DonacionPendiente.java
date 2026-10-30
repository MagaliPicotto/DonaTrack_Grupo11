package com.logistica.servicio_logistica.donacionAsignada.models;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

/** Donación recibida que todavía no se agrupó en una entrega (se procesa en el job diario de las 22:00). */
@Document(collection = "donaciones_pendientes")
public class DonacionPendiente {

    @Id
    private String id;

    @Field("donacion")
    private DonacionAsignada donacion;

    public DonacionPendiente() {
    }

    public DonacionPendiente(DonacionAsignada donacion) {
        this.donacion = donacion;
    }

    public String getId() { return id; }
    public DonacionAsignada getDonacion() { return donacion; }
}
