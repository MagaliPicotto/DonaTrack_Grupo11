package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.necesidad.dto.response.NecesidadResponse;

/** Una opción de asignación: la entidad y la necesidad concreta que recibiría la donación. */
public record OpcionAsignacionResponse(
    UUID idEntidad,
    String razonSocial,
    String documentoEntidad,
    NecesidadResponse necesidad
) {
    public static OpcionAsignacionResponse de(AsignacionPosible opcion) {
        EntidadBeneficiaria entidad = opcion.getEntidad();
        return new OpcionAsignacionResponse(
            entidad.getId(),
            entidad.getPersonaJuridica().getRazonSocial(),
            entidad.getPersonaJuridica().getDocumento().getDetalle(),
            NecesidadResponse.de(opcion.getNecesidad())
        );
    }
}
