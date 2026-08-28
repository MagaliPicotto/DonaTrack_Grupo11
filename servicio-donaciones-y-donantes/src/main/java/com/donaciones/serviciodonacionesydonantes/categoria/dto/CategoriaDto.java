package com.donaciones.serviciodonacionesydonantes.categoria.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public class CategoriaDto {
    @Schema(example = "Alimentos")
    private String nombre;

    public CategoriaDto() {}

    public CategoriaDto(String nombre) {
        this.nombre = nombre;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }
}
