
package com.logistica.servicio_logistica.donacionAsignada.dto;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;

public record DonacionAsignadaDto(
        int volumen,
        int altura,
        int carga,
        Direccion direccionAsignada
) {
}