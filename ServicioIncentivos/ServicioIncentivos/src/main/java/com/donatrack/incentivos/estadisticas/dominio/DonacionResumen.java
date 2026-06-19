package com.donatrack.incentivos.estadisticas.dominio;

import java.time.LocalDate;

public class DonacionResumen {

    private String categoria;
    private int cantidadBienes;
    private LocalDate fechaDonacion;
    private EstadoDonacion estadoDonacion;
    private Long idEntidadBeneficiaria;

    public DonacionResumen(
        String categoria,
        int cantidadBienes,
        LocalDate fechaDonacion,
        EstadoDonacion estadoDonacion,
        Long idEntidadBeneficiaria
    ) {
        this.categoria = categoria;
        this.cantidadBienes = cantidadBienes;
        this.fechaDonacion = fechaDonacion;
        this.estadoDonacion = estadoDonacion;
        this.idEntidadBeneficiaria = idEntidadBeneficiaria;
    }

    public String getCategoria() {
        return categoria;
    }

    public void setCategoria(String categoria) {
        this.categoria = categoria;
    }

    public int getCantidadBienes() {
        return cantidadBienes;
    }

    public void setCantidadBienes(int cantidadBienes) {
        this.cantidadBienes = cantidadBienes;
    }

    public LocalDate getFechaDonacion() {
        return fechaDonacion;
    }

    public void setFechaDonacion(LocalDate fechaDonacion) {
        this.fechaDonacion = fechaDonacion;
    }

    public EstadoDonacion getEstadoDonacion() {
        return estadoDonacion;
    }

    public void setEstadoDonacion(EstadoDonacion estadoDonacion) {
        this.estadoDonacion = estadoDonacion;
    }

    public Long getIdEntidadBeneficiaria() {
        return idEntidadBeneficiaria;
    }

    public void setIdEntidadBeneficiaria(Long idEntidadBeneficiaria) {
        this.idEntidadBeneficiaria = idEntidadBeneficiaria;
    }
}
