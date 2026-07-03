package com.logistica.servicio_logistica.request;

import java.util.Date;
import java.util.List;

import com.logistica.servicio_logistica.models.Direccion;

public class CrearEntregaRequest {

    private Date fechaEntrega;
    private Direccion direccion;
    private String patenteCamion;

    /** Ids de donaciones (del servicio de donaciones) a incluir en la entrega. */
    private List<Long> cargaInicial;

    public CrearEntregaRequest(Date fechaEntrega, Direccion direccion,
                                String patenteCamion, List<Long> cargaInicial) {
        this.fechaEntrega = fechaEntrega;
        this.direccion = direccion;
        this.patenteCamion = patenteCamion;
        this.cargaInicial = cargaInicial;
    }

    public Date getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(Date fechaEntrega) { this.fechaEntrega = fechaEntrega; }

    public Direccion getDireccion() { return direccion; }
    public void setDireccion(Direccion direccion) { this.direccion = direccion; }

    public String getPatenteCamion() { return patenteCamion; }
    public void setPatenteCamion(String patenteCamion) { this.patenteCamion = patenteCamion; }

    public List<Long> getCargaInicial() { return cargaInicial; }
    public void setCargaInicial(List<Long> cargaInicial) { this.cargaInicial = cargaInicial; }
}
