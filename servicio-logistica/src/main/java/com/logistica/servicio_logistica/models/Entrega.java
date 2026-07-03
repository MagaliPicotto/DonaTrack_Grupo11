package com.logistica.servicio_logistica.models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Entrega {

    private Long id;
    private Date fechaEntrega;
    private Camion camion;
    private Direccion direccion;
    private List<DonacionAsignada> carga;
    private List<EstadoEntrega> historialEstadoEntrega;

    public Entrega(Long id, Date fechaEntrega, Camion camion, Direccion direccion,
                   List<DonacionAsignada> carga) {
        this.id = id;
        this.fechaEntrega = fechaEntrega;
        this.camion = camion;
        this.direccion = direccion;
        this.carga = carga != null ? carga : new ArrayList<>();
        this.historialEstadoEntrega = new ArrayList<>();
        this.historialEstadoEntrega.add(new EstadoEntrega(new Date(), TipoEstadoEntrega.PENDIENTE));
    }

    public void modificarEstado(TipoEstadoEntrega nuevoEstado) {
        this.historialEstadoEntrega.add(new EstadoEntrega(new Date(), nuevoEstado));
    }

    public TipoEstadoEntrega getEstadoActual() {
        return this.historialEstadoEntrega.get(this.historialEstadoEntrega.size() - 1).getTipoEstado();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Date getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(Date fechaEntrega) { this.fechaEntrega = fechaEntrega; }

    public Camion getCamion() { return camion; }
    public void setCamion(Camion camion) { this.camion = camion; }

    public Direccion getDireccion() { return direccion; }
    public void setDireccion(Direccion direccion) { this.direccion = direccion; }

    public List<DonacionAsignada> getCarga() { return carga; }
    public void setCarga(List<DonacionAsignada> carga) { this.carga = carga; }

    public List<EstadoEntrega> getHistorialEstadoEntrega() { return historialEstadoEntrega; }
    public void setHistorialEstadoEntrega(List<EstadoEntrega> historialEstadoEntrega) {
        this.historialEstadoEntrega = historialEstadoEntrega;
    }
}
