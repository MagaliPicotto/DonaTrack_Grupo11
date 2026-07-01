package com.donaciones.serviciodonacionesydonantes.logistica.request;

import java.util.Date;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

public class CrearEntregaRequest {

    private Date fechaEntrega;
    private Direccion direccion;
    private Long idEntidadDestino;
    private int idCamion;
    private List<DonacionIndependiente> cargaInicial;

    public CrearEntregaRequest(Date fechaEntrega, Direccion direccion,
                                Long idEntidadDestino, int idCamion, List<DonacionIndependiente> cargaInicial) {
        this.fechaEntrega = fechaEntrega;
        this.direccion = direccion;
        this.idEntidadDestino = idEntidadDestino;
        this.idCamion = idCamion;
        this.cargaInicial = cargaInicial;
    }

    public Date getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(Date fechaEntrega) { this.fechaEntrega = fechaEntrega; }

    public Direccion getDireccion() { return direccion; }
    public void setDireccion(Direccion direccion) { this.direccion = direccion; }

    public Long getIdEntidadDestino() { return idEntidadDestino; }
    public void setIdEntidadDestino(Long idEntidadDestino) { this.idEntidadDestino = idEntidadDestino; }

    public int getIdCamion() { return idCamion; }
    public void setIdCamion(int idCamion) { this.idCamion = idCamion; }

    public List<DonacionIndependiente> getCargaInicial() { return cargaInicial; }
    public void setCargaInicial(List<DonacionIndependiente> cargaInicial) { this.cargaInicial = cargaInicial; }
}