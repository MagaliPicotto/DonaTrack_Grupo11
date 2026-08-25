package com.donatrack.incentivos.donaciones.dominio;

import java.time.LocalDate;

import com.donatrack.incentivos.perfil.dominio.Documento;

public class DonacionResumen {

    private String categoria;
    private int cantidadBienes;
    private LocalDate fechaDonacion;
    private EstadoDonacion estadoDonacion;
    private Documento documentoEntidadBeneficiaria;

    public DonacionResumen(
        String categoria,
        int cantidadBienes,
        LocalDate fechaDonacion,
        EstadoDonacion estadoDonacion,
        Documento documentoEntidadBeneficiaria
    ) {
        this.categoria = categoria;
        this.cantidadBienes = cantidadBienes;
        this.fechaDonacion = fechaDonacion;
        this.estadoDonacion = estadoDonacion;
        this.documentoEntidadBeneficiaria = documentoEntidadBeneficiaria;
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

    public Documento getDocumentoEntidadBeneficiaria() {
        return documentoEntidadBeneficiaria;
    }

    public void setDocumentoEntidadBeneficiaria(Documento documentoEntidadBeneficiaria) {
        this.documentoEntidadBeneficiaria = documentoEntidadBeneficiaria;
    }
}
