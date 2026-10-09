package com.logistica.servicio_logistica.camion.models;

public class Camion {

    private String patente;
    private int volumen;
    private int altura;
    private int peso;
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