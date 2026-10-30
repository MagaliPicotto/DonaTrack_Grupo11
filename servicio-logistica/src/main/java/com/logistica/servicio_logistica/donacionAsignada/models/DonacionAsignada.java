package com.logistica.servicio_logistica.donacionAsignada.models;

import java.util.UUID;

import org.springframework.data.mongodb.core.mapping.Field;

public class DonacionAsignada {

    @Field("id")
    private UUID id;

    @Field("volumen")
    private float volumen;

    @Field("altura")
    private float altura;

    @Field("peso")
    private float peso;

    @Field("direccion")
    private Direccion direccion;
    
    public DonacionAsignada() {
    }

    public DonacionAsignada(float volumen, float altura, float peso, Direccion direccion) {
        this.volumen = volumen;
        this.altura = altura;
        this.peso = peso;
        this.direccion = direccion;
    }

    public DonacionAsignada(UUID id, float volumen, float altura, float peso, Direccion direccion) {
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

    public float getVolumen() {
        return volumen;
    }

    public void setVolumen(float volumen) {
        this.volumen = volumen;
    }

    public float getAltura() {
        return altura;
    }

    public void setAltura(float altura) {
        this.altura = altura;
    }

    public float getPeso() {
        return peso;
    }

    public void setPeso(float peso) {
        this.peso = peso;
    }

    public Direccion getDireccion() {
        return direccion;
    }

    public void setDireccion(Direccion direccion) {
        this.direccion = direccion;
    }
}