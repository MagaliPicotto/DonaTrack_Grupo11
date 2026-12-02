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

    /** Chofer que inició la ruta (id de usuario de autenticación); null si no se inició o la inició el admin. */
    @Field("id_chofer")
    private String idChofer;

    /** Cuándo se inició la ruta; null si todavía no. */
    @Field("fecha_inicio")
    private java.time.LocalDateTime fechaInicio;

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

    public String getIdChofer() { return idChofer; }
    public void setIdChofer(String idChofer) { this.idChofer = idChofer; }
    public java.time.LocalDateTime getFechaInicio() { return fechaInicio; }
    public void setFechaInicio(java.time.LocalDateTime fechaInicio) { this.fechaInicio = fechaInicio; }

    /** Una ruta iniciada por un chofer solo la sigue ese chofer (null = sin chofer: la puede seguir cualquiera). */
    public boolean laPuedeSeguir(String otroChofer) {
        return idChofer == null || otroChofer == null || idChofer.equals(otroChofer);
    }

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


}