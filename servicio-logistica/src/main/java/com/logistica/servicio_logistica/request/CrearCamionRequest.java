package com.logistica.servicio_logistica.request;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Datos para dar de alta un camión disponible para reparto, con su capacidad máxima")
public class CrearCamionRequest {

    @Schema(description = "Patente del camión", example = "AB123CD")
    private String patente;

    @Schema(description = "Volumen máximo (capacidad) del camión", example = "50")
    private int volumen;

    @Schema(description = "Altura máxima (capacidad) del camión", example = "3")
    private int altura;

    @Schema(description = "Carga (peso) máxima que soporta el camión", example = "1000")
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
