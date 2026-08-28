package com.donaciones.serviciodonacionesydonantes.categoria.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public class SubcategoriaDto {
    @Schema(example = "Leche")
    private String nombre;

    @Schema(example = "LITRO", allowableValues = {
        "KILOGRAMO", "GRAMO", "LITRO", "MILILITRO", "METRO", "CENTIMETRO", "UNIDAD"
    })
    private String unidadMedida;

    public SubcategoriaDto() {}

    public SubcategoriaDto(String nombre, String unidadMedida) {
        this.nombre = nombre;
        this.unidadMedida = unidadMedida;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(String unidadMedida) {
        this.unidadMedida = unidadMedida;
    }
}
