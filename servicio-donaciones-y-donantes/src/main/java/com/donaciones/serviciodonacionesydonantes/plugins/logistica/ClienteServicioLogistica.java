package com.donaciones.serviciodonacionesydonantes.plugins.logistica;

import java.util.List;

import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.DonacionAsignadaLogisticaDto;
import com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto.EntregaLogisticaDto;

public interface ClienteServicioLogistica {

    void compartirDonacionesAsignadas(List<DonacionAsignadaLogisticaDto> donacionesAsignadas);

    List<EntregaLogisticaDto> obtenerEstadoEntrega(List<Long> idsDonaciones);
}
