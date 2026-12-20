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

    /** Cuándo el chofer terminó el recorrido (después de pasar por la última parada); null si todavía no. */
    @Field("fecha_fin")
    private java.time.LocalDateTime fechaFin;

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
    public java.time.LocalDateTime getFechaFin() { return fechaFin; }
    public void setFechaFin(java.time.LocalDateTime fechaFin) { this.fechaFin = fechaFin; }

    /**
     * El camión ya está en la parada de esa entrega o la dejó atrás: el chofer marcó que llegó («siguiente», que en la
     * hoja es «Llegué a la parada N») o terminó el recorrido. Desde ahí la entidad puede confirmar la recepción o informar que no llegó.
     */
    public boolean llegoA(String idEntrega) {
        if (fechaFin != null) {
            return true;
        }
        int indice = idsEntregas == null ? -1 : idsEntregas.indexOf(idEntrega);
        return indice >= 0 && proximaEntrega > indice;
    }

    /**
     * Cómo va la ruta respecto de esa parada: SIN_INICIAR (el chofer no la inició), EN_CAMINO (salió y todavía no
     * llegó a esa parada), LLEGO (está en ella o ya la dejó atrás) o FINALIZADO (terminó o se cerró por el día).
     */
    public String recorridoPara(String idEntrega) {
        if (fechaFin != null) {
            return "FINALIZADO";
        }
        if (fechaInicio == null) {
            return "SIN_INICIAR";
        }
        return llegoA(idEntrega) ? "LLEGO" : "EN_CAMINO";
    }

    /** El chofer ya llegó a todas las paradas (marcó la última con «siguiente»). */
    public boolean recorrida() {
        return idsEntregas == null || proximaEntrega >= idsEntregas.size();
    }

    /**
     * El chofer termina el recorrido. Solo si la ruta está iniciada, la sigue él y ya pasó por todas las paradas
     * (IllegalStateException si no). Las entregas no cambian: cada entidad confirma o informa que no recibió.
     */
    public void finalizar(String idChofer) {
        if (fechaInicio == null) {
            throw new IllegalStateException("La ruta todavía no se inició.");
        }
        if (!laPuedeSeguir(idChofer)) {
            throw new IllegalStateException("La ruta la sigue otro chofer.");
        }
        if (!recorrida()) {
            throw new IllegalStateException("Todavía quedan paradas por recorrer.");
        }
        if (fechaFin == null) {
            fechaFin = java.time.LocalDateTime.now();
        }
    }

    /**
     * Cierre automático de una ruta de un día anterior que quedó abierta: se da por terminado el recorrido sin
     * revisar al chofer ni las paradas, así cada entidad (o el admin) puede confirmar o informar que no recibió.
     */
    public void cerrarPorDiaVencido() {
        if (fechaFin == null) {
            fechaFin = java.time.LocalDateTime.now();
        }
    }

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