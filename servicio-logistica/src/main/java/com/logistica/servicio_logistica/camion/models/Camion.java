package com.logistica.servicio_logistica.camion.models;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;

@Document(collection = "camiones")
public class Camion {

    @Id
    private String patente;

    @Field("volumen")
    private int volumen;

    @Field("altura")
    private int altura;

    @Field("peso_maxima")
    private int peso;

    @Field("disponible")
    private boolean disponible;

    public Camion() {
    }

    public Camion(String patente, int volumen, int altura, int peso, boolean disponible) {
        this.patente = patente;
        this.volumen = volumen;
        this.altura = altura;
        this.peso = peso;
        this.disponible = disponible;
    }

    public String getPatente() { return patente; }
    public void setPatente(String patente) { this.patente = patente; }

    public int getVolumen() { return volumen; }
    public void setVolumen(int volumen) { this.volumen = volumen; }

    public int getAltura() { return altura; }
    public void setAltura(int altura) { this.altura = altura; }

    public int getPeso() { return peso; }
    public void setPeso(int peso) { this.peso = peso; }

    public boolean estaDisponible() { return disponible; }
    public void setDisponible(boolean disponible) { this.disponible = disponible; }
}