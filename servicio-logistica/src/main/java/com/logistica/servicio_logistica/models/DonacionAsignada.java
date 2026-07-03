package com.logistica.servicio_logistica.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Espacio y destino que ocupa una donación asignada para traslado")
public class DonacionAsignada {

    @Schema(description = "Volumen que ocupa la donación", example = "10")
    private int volumen;

    @Schema(description = "Altura que ocupa la donación", example = "5")
    private int altura;

    @Schema(description = "Carga (peso) de la donación", example = "20")
    private int carga;

    @Schema(description = "Dirección a la que debe trasladarse esta donación")
    private Direccion direccionAsignada;

    public DonacionAsignada(int volumen, int altura, int carga, Direccion direccionAsignada) {
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
        this.direccionAsignada = direccionAsignada;
    }

    public int getVolumen() { return volumen; }
    public void setVolumen(int volumen) { this.volumen = volumen; }

    public int getAltura() { return altura; }
    public void setAltura(int altura) { this.altura = altura; }

    public int getCarga() { return carga; }
    public void setCarga(int carga) { this.carga = carga; }

    public Direccion getDireccionAsignada() { return direccionAsignada; }
    public void setDireccionAsignada(Direccion direccionAsignada) { this.direccionAsignada = direccionAsignada; }
}
