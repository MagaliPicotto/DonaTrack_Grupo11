// dto/asignacion/EntidadBeneficiariaDTO.java
package com.donaciones.serviciodonacionesydonantes.dto.asignacionDto;

public record EntidadBeneficiariaDTO(
    String razonSocial,
    String documento,
    int cantidadNecesidadesInsatisfechas
) {}