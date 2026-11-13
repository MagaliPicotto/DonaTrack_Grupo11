package com.logistica.servicio_logistica.camion.models;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;
import org.springframework.data.annotation.Id;
import com.fasterxml.jackson.annotation.JsonProperty;

@Document(collection = "camiones")
public class Camion {

    @Id
    private String patente;

    @Field("volumen")
    private float volumen;

    @Field("altura")
    private float altura;

    @Field("peso_maxima")
    private float peso;

    @Field("disponible")
    private boolean disponible;

    public Camion() {
    }

    public Camion(String patente, float volumen, float altura, float peso, boolean disponible) {
        this.patente = patente;
        this.volumen = volumen;
        this.altura = altura;
        this.peso = peso;
        this.disponible = disponible;
    }

    public String getPatente() { return patente; }
    public void setPatente(String patente) { this.patente = patente; }

    public float getVolumen() { return volumen; }
    public void setVolumen(float volumen) { this.volumen = volumen; }

    public float getAltura() { return altura; }
    public void setAltura(float altura) { this.altura = altura; }

    public float getPeso() { return peso; }
    public void setPeso(float peso) { this.peso = peso; }

    // Jackson solo reconoce getters get…/is…: sin esto "disponible" no viajaba en las respuestas (GET /camiones).
    @JsonProperty("disponible")
    public boolean estaDisponible() { return disponible; }
    public void setDisponible(boolean disponible) { this.disponible = disponible; }
}