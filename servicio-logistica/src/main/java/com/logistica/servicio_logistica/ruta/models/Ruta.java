package com.logistica.servicio_logistica.ruta.models;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "rutas")
public class Ruta {

    @Id
    private String id;

    @Field("patente_camion")
    private String patenteCamion;

    @Field("fecha")
    private LocalDate fecha;

    @Field("ids_entregas")
    private List<String> idsEntregas;

    @Field("proxima_entrega")
    private int proximaEntrega;

    public Ruta() {
    }

    public Ruta(String patenteCamion, LocalDate fecha, List<String> idsEntregas) {
        if (fecha == null) { fecha = LocalDate.now(); }

        this.patenteCamion = patenteCamion;
        this.fecha = fecha;
        this.idsEntregas = idsEntregas;
        this.proximaEntrega = 0;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getPatenteCamion() { return patenteCamion; }
    public void setPatenteCamion(String patenteCamion) { this.patenteCamion = patenteCamion; }

    public LocalDate getFecha() { return fecha; }

    public List<String> getIdsEntregas() { return idsEntregas; }
    public void setIdsEntregas(List<String> idsEntregas) { this.idsEntregas = idsEntregas; }

    public int getProximaEntrega() { return proximaEntrega; }
    public void setProximaEntrega(int proximaEntrega) { this.proximaEntrega = proximaEntrega; }

    public String obtenerProximaEntregaId() {
        if (proximaEntrega < idsEntregas.size()) {
            String idEntrega = idsEntregas.get(proximaEntrega);
            proximaEntrega++;
            return idEntrega;
        }
        return null;
    }

    public void iniciar() {
    // lógica para marcar la ruta como iniciada
}

}