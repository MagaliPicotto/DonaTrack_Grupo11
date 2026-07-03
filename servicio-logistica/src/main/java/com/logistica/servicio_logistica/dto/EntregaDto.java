package com.logistica.servicio_logistica.dto;

import java.util.Date;
import java.util.List;

import com.logistica.servicio_logistica.models.Direccion;
import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.models.EstadoEntrega;
import com.logistica.servicio_logistica.models.TipoEstadoEntrega;

public class EntregaDto {

    private Long id;
    private Date fechaEntrega;
    private Direccion direccion;
    private String patenteCamion;
    private TipoEstadoEntrega estadoActual;
    private List<EstadoEntrega> historialEstadoEntrega;
    private List<Long> carga;

    public EntregaDto(Entrega entrega) {
        this.id = entrega.getId();
        this.fechaEntrega = entrega.getFechaEntrega();
        this.direccion = entrega.getDireccion();
        this.patenteCamion = entrega.getCamion() != null ? entrega.getCamion().getPatente() : null;
        this.estadoActual = entrega.getEstadoActual();
        this.historialEstadoEntrega = entrega.getHistorialEstadoEntrega();
        this.carga = entrega.getCarga();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Date getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(Date fechaEntrega) { this.fechaEntrega = fechaEntrega; }

    public Direccion getDireccion() { return direccion; }
    public void setDireccion(Direccion direccion) { this.direccion = direccion; }

    public String getPatenteCamion() { return patenteCamion; }
    public void setPatenteCamion(String patenteCamion) { this.patenteCamion = patenteCamion; }

    public TipoEstadoEntrega getEstadoActual() { return estadoActual; }
    public void setEstadoActual(TipoEstadoEntrega estadoActual) { this.estadoActual = estadoActual; }

    public List<EstadoEntrega> getHistorialEstadoEntrega() { return historialEstadoEntrega; }
    public void setHistorialEstadoEntrega(List<EstadoEntrega> historialEstadoEntrega) {
        this.historialEstadoEntrega = historialEstadoEntrega;
    }

    public List<Long> getCarga() { return carga; }
    public void setCarga(List<Long> carga) { this.carga = carga; }
}
