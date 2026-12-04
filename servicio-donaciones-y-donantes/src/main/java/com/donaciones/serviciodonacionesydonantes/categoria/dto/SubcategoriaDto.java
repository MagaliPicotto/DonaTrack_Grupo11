package com.donaciones.serviciodonacionesydonantes.categoria.dto;

import io.swagger.v3.oas.annotations.media.Schema;

public class SubcategoriaDto {
    @Schema(example = "Leche")
    private String nombre;

    @Schema(example = "LITRO", allowableValues = {
        "KILOGRAMO", "GRAMO", "LITRO", "MILILITRO", "METRO", "CENTIMETRO", "UNIDAD"
    })
    private String unidadMedida;

    @Schema(example = "VENCIMIENTO", allowableValues = {"VENCIMIENTO", "ESTADO", "NINGUNO"},
        description = "Dato extra que se pide al donar: fecha de vencimiento, estado nuevo/usado o ninguno. "
            + "Si no viene: vencimiento para Alimentos y estado para el resto.")
    private String datoRequerido;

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

    public String getDatoRequerido() {
        return datoRequerido;
    }

    public void setDatoRequerido(String datoRequerido) {
        this.datoRequerido = datoRequerido;
    }

    public String getUnidadMedida() {
        return unidadMedida;
    }

    public void setUnidadMedida(String unidadMedida) {
        this.unidadMedida = unidadMedida;
    }
}
