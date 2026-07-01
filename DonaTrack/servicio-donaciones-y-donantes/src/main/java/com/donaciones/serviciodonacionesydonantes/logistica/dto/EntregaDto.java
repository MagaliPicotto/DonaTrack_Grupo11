package com.donaciones.serviciodonacionesydonantes.logistica.dto;

import java.util.Date;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.logistica.models.Entrega;
import com.donaciones.serviciodonacionesydonantes.logistica.models.EstadoEntrega;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

public class EntregaDto {

    private Long id;
    private Date fechaEntrega;
    private Direccion direccion;
    private EstadoEntrega estado;
    private String idEntidadDestino; // ← LO PUSE EN STRING PQ MAPEA CON EL DOCUEMNTO DE LA PERSONA JURIDICA 
    private String nombreEntidadDestino;
    private int patentesCamion;
    private List<DonacionIndependiente> carga;

    public EntregaDto(Entrega entrega) {
        this.id = entrega.getId();
        this.fechaEntrega = entrega.getFechaEntrega();
        this.direccion = entrega.getDireccion();
        this.estado = entrega.getEstado();
        this.idEntidadDestino = entrega.getEntidadDestino().getPersonaJuridica().getDocumento().getDetalle();
        this.nombreEntidadDestino = entrega.getEntidadDestino().getPersonaJuridica().getRazonSocial();
        this.patentesCamion = entrega.getCamion().getPatente();
        this.carga = entrega.getCarga();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Date getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(Date fechaEntrega) { this.fechaEntrega = fechaEntrega; }

    public Direccion getDireccion() { return direccion; }
    public void setDireccion(Direccion direccion) { this.direccion = direccion; }

    public EstadoEntrega getEstado() { return estado; }
    public void setEstado(EstadoEntrega estado) { this.estado = estado; }

    public String getIdEntidadDestino() { return idEntidadDestino; }
    public void setIdEntidadDestino(String idEntidadDestino) { this.idEntidadDestino = idEntidadDestino; }

    public String getNombreEntidadDestino() { return nombreEntidadDestino; }
    public void setNombreEntidadDestino(String nombreEntidadDestino) { this.nombreEntidadDestino = nombreEntidadDestino; }

    public int getPatentesCamion() { return patentesCamion; }
    public void setPatentesCamion(int patentesCamion) { this.patentesCamion = patentesCamion; }

    public List<DonacionIndependiente> getCarga() { return carga; }
    public void setCarga(List<DonacionIndependiente> carga) { this.carga = carga; }
}