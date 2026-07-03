package com.logistica.servicio_logistica.request;

import java.util.List;

import com.logistica.servicio_logistica.models.DonacionAsignada;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * Cuerpo del request usado para registrar en el pool del GestorEntregas las
 * donaciones que ya fueron asignadas para traslado. Estos datos llegan desde
 * el servicio externo de donaciones (servicio-donaciones-y-donantes) una vez
 * que allí se decidió qué donaciones se van a trasladar.
 */
@Schema(description = "Lote de donaciones ya asignadas para traslado, a registrar en el pool interno")
public class AgregarDonacionesAsignadasRequest {

    @Schema(description = "Donaciones asignadas a incorporar al pool")
    private List<DonacionAsignada> donaciones;

    public AgregarDonacionesAsignadasRequest(List<DonacionAsignada> donaciones) {
        this.donaciones = donaciones;
    }

    public List<DonacionAsignada> getDonaciones() { return donaciones; }
    public void setDonaciones(List<DonacionAsignada> donaciones) { this.donaciones = donaciones; }
}
