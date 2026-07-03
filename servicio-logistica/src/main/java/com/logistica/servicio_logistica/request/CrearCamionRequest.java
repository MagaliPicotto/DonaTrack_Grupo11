package com.logistica.servicio_logistica.request;

public class CrearCamionRequest {

    private String patente;
    private int volumen;
    private int altura;
    private int carga;

    public CrearCamionRequest(String patente, int volumen, int altura, int carga) {
        this.patente = patente;
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
    }

    public String getPatente() { return patente; }
    public void setPatente(String patente) { this.patente = patente; }

    public int getVolumen() { return volumen; }
    public void setVolumen(int volumen) { this.volumen = volumen; }

    public int getAltura() { return altura; }
    public void setAltura(int altura) { this.altura = altura; }

    public int getCarga() { return carga; }
    public void setCarga(int carga) { this.carga = carga; }
}
