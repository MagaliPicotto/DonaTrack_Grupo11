// dto/asignacion/EntidadBeneficiariaDTO.java
package com.donaciones.serviciodonacionesydonantes.asignacion.dto;

public record EntidadBeneficiariaDTO(
    String razonSocial,
    String documento,
    int cantidadNecesidadesInsatisfechas
) {}