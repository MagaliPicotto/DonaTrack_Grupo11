package com.donaciones.serviciodonacionesydonantes.plugins.dto;

import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

public class CargarAsignacionDTO {
    private final int volumen;
    private final int altura;
    private final int peso;
    private final Direccion direccion;

    public CargarAsignacionDTO(int volumen, int altura, int peso, Direccion direccion) {
        this.volumen = volumen;
        this.altura = altura;
        this.peso = peso;
        this.direccion = direccion;
    }

    public int getVolumen() {
        return volumen;
    }

    public int getAltura() {
        return altura;
    }

    public int getPeso() {
        return peso;
    }

    public Direccion getDireccion() {
        return direccion;
    }
}
