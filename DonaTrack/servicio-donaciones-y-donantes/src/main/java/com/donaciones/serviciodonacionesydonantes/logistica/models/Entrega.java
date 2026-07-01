package com.donaciones.serviciodonacionesydonantes.logistica.models;

import java.util.Date;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

public class Entrega {

    private Long id;
    private Date fechaEntrega;
    private Camion camion;
    private Direccion direccion;
    private List<DonacionIndependiente> carga;
    private EstadoEntrega estado;
    private EntidadBeneficiaria entidadDestino;

    public Entrega(Long id, Date fechaEntrega, Camion camion, Direccion direccion,
                   List<DonacionIndependiente> carga, EntidadBeneficiaria entidadDestino) {
        this.id = id;
        this.fechaEntrega = fechaEntrega;
        this.camion = camion;
        this.direccion = direccion;
        this.carga = carga;
        this.estado = EstadoEntrega.PENDIENTE;
        this.entidadDestino = entidadDestino;
    }

    public void agregarDoancion(DonacionIndependiente donacion) {
        this.carga.add(donacion);
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Date getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(Date fechaEntrega) { this.fechaEntrega = fechaEntrega; }

    public Camion getCamion() { return camion; }
    public void setCamion(Camion camion) { this.camion = camion; }

    public Direccion getDireccion() { return direccion; }
    public void setDireccion(Direccion direccion) { this.direccion = direccion; }

    public List<DonacionIndependiente> getCarga() { return carga; }
    public void setCarga(List<DonacionIndependiente> carga) { this.carga = carga; }

    public EstadoEntrega getEstado() { return estado; }
    public void setEstado(EstadoEntrega estado) { this.estado = estado; }

    public EntidadBeneficiaria getEntidadDestino() { return entidadDestino; }
    public void setEntidadDestino(EntidadBeneficiaria entidadDestino) { this.entidadDestino = entidadDestino; }
}