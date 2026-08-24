package com.logistica.servicio_logistica.camion.models;

public class Camion {

    private String patente;
    private int volumen;
    private int altura;
    private int carga;
    private boolean disponible;

    public Camion(String patente, int volumen, int altura, int carga, boolean disponible) {
        this.patente = patente;
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
        this.disponible = disponible;
    }

    public String getPatente() { return patente; }
    public void setPatente(String patente) { this.patente = patente; }

    public int getVolumen() { return volumen; }
    public void setVolumen(int volumen) { this.volumen = volumen; }

    public int getAltura() { return altura; }
    public void setAltura(int altura) { this.altura = altura; }

    public int getCarga() { return carga; }
    public void setCarga(int carga) { this.carga = carga; }

    public boolean estaDisponible() { return disponible; }
    public void setDisponible(boolean disponible) { this.disponible = disponible; }
}