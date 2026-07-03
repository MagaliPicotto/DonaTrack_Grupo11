package com.logistica.servicio_logistica.models;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Donación ya asignada para traslado: peso/volumen/altura que ocupa y dirección de destino")
public class DonacionAsignada {

    @Schema(description = "Id de la donación en el servicio de donaciones", example = "1")
    private Long idDonacion;

    @Schema(description = "Volumen que ocupa la donación", example = "10")
    private int volumen;

    @Schema(description = "Altura que ocupa la donación", example = "5")
    private int altura;

    @Schema(description = "Peso de la donación", example = "20")
    private int carga;

    @Schema(description = "Dirección a la que debe trasladarse esta donación")
    private Direccion direccionAsignada;

    public DonacionAsignada(Long idDonacion, int volumen, int altura, int carga, Direccion direccionAsignada) {
        this.idDonacion = idDonacion;
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
        this.direccionAsignada = direccionAsignada;
    }

    public Long getIdDonacion() { return idDonacion; }
    public void setIdDonacion(Long idDonacion) { this.idDonacion = idDonacion; }

    public int getVolumen() { return volumen; }
    public void setVolumen(int volumen) { this.volumen = volumen; }

    public int getAltura() { return altura; }
    public void setAltura(int altura) { this.altura = altura; }

    public int getCarga() { return carga; }
    public void setCarga(int carga) { this.carga = carga; }

    public Direccion getDireccionAsignada() { return direccionAsignada; }
    public void setDireccionAsignada(Direccion direccionAsignada) { this.direccionAsignada = direccionAsignada; }
}
