package com.logistica.servicio_logistica.request;

import java.util.List;

import com.logistica.servicio_logistica.models.DonacionAsignada;

/**
 * Cuerpo del request usado para registrar en el pool del GestorEntregas las
 * donaciones que ya fueron asignadas para traslado. Estos datos llegan desde
 * el servicio externo de donaciones (servicio-donaciones-y-donantes) una vez
 * que allí se decidió qué donaciones se van a trasladar.
 */
public class AgregarDonacionesAsignadasRequest {

    private List<DonacionAsignada> donaciones;

    public AgregarDonacionesAsignadasRequest(List<DonacionAsignada> donaciones) {
        this.donaciones = donaciones;
    }

    public List<DonacionAsignada> getDonaciones() { return donaciones; }
    public void setDonaciones(List<DonacionAsignada> donaciones) { this.donaciones = donaciones; }
}
