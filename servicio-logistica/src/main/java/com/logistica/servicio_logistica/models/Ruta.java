package com.logistica.servicio_logistica.models;

import java.util.Date;
import java.util.List;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Ruta de reparto: un camión, una fecha y las entregas que debe realizar")
public class Ruta {

    @Schema(description = "Camión asignado a la ruta")
    private Camion camion;

    @Schema(description = "Fecha de la ruta")
    private Date fecha;

    @Schema(description = "Entregas que componen la ruta, en orden")
    private List<Entrega> entregas;

    public Ruta(Camion camion, Date fecha, List<Entrega> entregas) {
        this.camion = camion;
        this.fecha = fecha;
        this.entregas = entregas;
    }

    public Entrega obtenerProximaEntrega() {
        if (this.entregas == null) return null;
        return this.entregas.stream()
                .filter(e -> e.getEstadoActual() == TipoEstadoEntrega.PENDIENTE
                        || e.getEstadoActual() == TipoEstadoEntrega.EN_TRASLADO)
                .findFirst()
                .orElse(null);
    }

    public Camion getCamion() { return camion; }
    public void setCamion(Camion camion) { this.camion = camion; }

    public Date getFecha() { return fecha; }
    public void setFecha(Date fecha) { this.fecha = fecha; }

    public List<Entrega> getEntregas() { return entregas; }
    public void setEntregas(List<Entrega> entregas) { this.entregas = entregas; }
}
