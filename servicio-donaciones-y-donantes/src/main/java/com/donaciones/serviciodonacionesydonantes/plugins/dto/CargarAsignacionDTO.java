package com.donaciones.serviciodonacionesydonantes.plugins.dto;

import com.donaciones.serviciodonacionesydonantes.persona.models.Direccion;

public class CargarAsignacionDTO {
    private final Integer id;
    private final int volumen;
    private final int altura;
    private final int carga;
    private final Direccion direccionAsignada;

    public CargarAsignacionDTO(Integer id, int volumen, int altura, int carga, Direccion direccionAsignada) {
        this.id = id;
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
        this.direccionAsignada = direccionAsignada;
    }

    public Integer getId() {
        return id;
    }

    public int getVolumen() {
        return volumen;
    }

    public int getAltura() {
        return altura;
    }

    public int getCarga() {
        return carga;
    }

    public Direccion getDireccionAsignada() {
        return direccionAsignada;
    }
}
