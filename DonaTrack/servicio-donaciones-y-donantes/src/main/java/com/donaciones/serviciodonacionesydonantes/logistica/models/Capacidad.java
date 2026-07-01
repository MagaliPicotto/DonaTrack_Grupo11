package com.donaciones.serviciodonacionesydonantes.logistica.models;

public class Capacidad {

    private int volumen;
    private int altura;
    private int carga;

    public Capacidad(int volumen, int altura, int carga) {
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
    }

    public int getVolumen() { return volumen; }
    public void setVolumen(int volumen) { this.volumen = volumen; }

    public int getAltura() { return altura; }
    public void setAltura(int altura) { this.altura = altura; }

    public int getCarga() { return carga; }
    public void setCarga(int carga) { this.carga = carga; }
}