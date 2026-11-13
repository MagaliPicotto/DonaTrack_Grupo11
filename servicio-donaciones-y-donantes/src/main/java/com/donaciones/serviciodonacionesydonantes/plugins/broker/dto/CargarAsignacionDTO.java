package com.donaciones.serviciodonacionesydonantes.plugins.broker.dto;

import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

/** Donación asignada que se le manda al broker (POST /donaciones) para planificar su entrega. */
public record CargarAsignacionDTO(UUID id, float volumen, float altura, float peso, DireccionDTO direccion) {

    public static CargarAsignacionDTO de(UUID id, float volumen, float altura, float peso, Direccion direccion) {
        return new CargarAsignacionDTO(id, volumen, altura, peso, direccion == null ? null : DireccionDTO.de(direccion));
    }

    /** Solo los campos que esperan el broker y logística (no la entidad JPA con su id y la ciudad del catálogo). */
    public record DireccionDTO(
        String calle,
        int numero,
        String ciudad,
        String provincia,
        String pais,
        String departamento,
        String codigoPostal
    ) {
        static DireccionDTO de(Direccion direccion) {
            return new DireccionDTO(
                direccion.getCalle(),
                direccion.getNumero(),
                direccion.getCiudad(),
                direccion.getProvincia(),
                direccion.getPais(),
                direccion.getDepartamento(),
                direccion.getCodigoPostal()
            );
        }
    }
}
