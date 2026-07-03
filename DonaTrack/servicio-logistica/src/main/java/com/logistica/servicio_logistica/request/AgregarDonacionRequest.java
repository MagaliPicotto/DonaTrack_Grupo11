package com.logistica.servicio_logistica.request;

import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;

public class AgregarDonacionRequest {

    private DonacionIndependiente donacion;

    public AgregarDonacionRequest(DonacionIndependiente donacion) {
        this.donacion = donacion;
    }

    public DonacionIndependiente getDonacion() { return donacion; }
    public void setDonacion(DonacionIndependiente donacion) { this.donacion = donacion; }
}