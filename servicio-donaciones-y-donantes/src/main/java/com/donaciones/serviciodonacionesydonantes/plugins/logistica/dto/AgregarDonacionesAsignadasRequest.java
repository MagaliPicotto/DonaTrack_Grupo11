package com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto;

import java.util.List;

public class AgregarDonacionesAsignadasRequest {
    private List<DonacionAsignadaLogisticaDto> donaciones;

    public AgregarDonacionesAsignadasRequest(List<DonacionAsignadaLogisticaDto> donaciones) {
        this.donaciones = donaciones;
    }

    public List<DonacionAsignadaLogisticaDto> getDonaciones() {
        return donaciones;
    }
}
