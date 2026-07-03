package com.donaciones.serviciodonacionesydonantes.plugins.logistica.dto;

public class DonacionAsignadaLogisticaDto {
    private Long idDonacion;
    private int volumen;
    private int altura;
    private int carga;
    private DireccionLogisticaDto direccionAsignada;

    public DonacionAsignadaLogisticaDto() {
    }

    public DonacionAsignadaLogisticaDto(
        Long idDonacion,
        int volumen,
        int altura,
        int carga,
        DireccionLogisticaDto direccionAsignada
    ) {
        this.idDonacion = idDonacion;
        this.volumen = volumen;
        this.altura = altura;
        this.carga = carga;
        this.direccionAsignada = direccionAsignada;
    }

    public Long getIdDonacion() { return idDonacion; }
    public int getVolumen() { return volumen; }
    public int getAltura() { return altura; }
    public int getCarga() { return carga; }
    public DireccionLogisticaDto getDireccionAsignada() { return direccionAsignada; }
}
