package com.logistica.servicio_logistica.donacionAsignada.models;

import java.util.UUID;

import org.springframework.data.mongodb.core.mapping.Field;

public class DonacionAsignada {

    @Field("id")
    private UUID id;

    @Field("volumen")
    private int volumen;

    @Field("altura")
    private int altura;

    @Field("peso")
    private int peso;

    @Field("direccion")
    private Direccion direccion;
    
    public DonacionAsignada() {
    }

    public DonacionAsignada(int volumen, int altura, int peso, Direccion direccion) {
        this.volumen = volumen;
        this.altura = altura;
        this.peso = peso;
        this.direccion = direccion;
    }

    public DonacionAsignada(UUID id, int volumen, int altura, int peso, Direccion direccion) {
        this.id = id;
        this.volumen = volumen;
        this.altura = altura;
        this.peso = peso;
        this.direccion = direccion;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public int getVolumen() {
        return volumen;
    }

    public void setVolumen(int volumen) {
        this.volumen = volumen;
    }

    public int getAltura() {
        return altura;
    }

    public void setAltura(int altura) {
        this.altura = altura;
    }

    public int getPeso() {
        return peso;
    }

    public void setPeso(int peso) {
        this.peso = peso;
    }

    public Direccion getDireccion() {
        return direccion;
    }

    public void setDireccion(Direccion direccion) {
        this.direccion = direccion;
    }
}