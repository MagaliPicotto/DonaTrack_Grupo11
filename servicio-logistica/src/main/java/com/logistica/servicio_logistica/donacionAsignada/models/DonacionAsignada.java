package com.logistica.servicio_logistica.donacionAsignada.models;

public class DonacionAsignada {

    private Integer id;
    private int volumen;
    private int altura;
    private int carga;
    private Direccion direccionAsignada;

    public DonacionAsignada() {
    }

    public DonacionAsignada(int volumen, int altura, int carga, Direccion direccionAsignada) {
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
        this.direccionAsignada = direccionAsignada;
    }

    public DonacionAsignada(Integer id, int volumen, int altura, int carga, Direccion direccionAsignada) {
        this.id = id;
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
        this.direccionAsignada = direccionAsignada;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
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

    public int getCarga() {
        return carga;
    }

    public void setCarga(int carga) {
        this.carga = carga;
    }

    public Direccion getDireccionAsignada() {
        return direccionAsignada;
    }

    public void setDireccionAsignada(Direccion direccionAsignada) {
        this.direccionAsignada = direccionAsignada;
    }
}