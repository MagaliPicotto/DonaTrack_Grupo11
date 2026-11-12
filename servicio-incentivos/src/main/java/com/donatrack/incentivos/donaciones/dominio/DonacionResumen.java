package com.donatrack.incentivos.donaciones.dominio;

import java.time.LocalDate;
import java.util.UUID;

import com.donatrack.incentivos.perfil.dominio.Documento;

public class DonacionResumen {

    private String categoria;
    private int cantidadBienes;
    private LocalDate fechaDonacion;
    private EstadoDonacion estadoDonacion;
    private Documento documentoEntidadBeneficiaria;
    // Quién donó: solo se usa en las estadísticas del sistema (donantes activos). Puede ser null.
    private UUID idDonante;

    public DonacionResumen(
        String categoria,
        int cantidadBienes,
        LocalDate fechaDonacion,
        EstadoDonacion estadoDonacion,
        Documento documentoEntidadBeneficiaria
    ) {
        this(categoria, cantidadBienes, fechaDonacion, estadoDonacion, documentoEntidadBeneficiaria, null);
    }

    public DonacionResumen(
        String categoria,
        int cantidadBienes,
        LocalDate fechaDonacion,
        EstadoDonacion estadoDonacion,
        Documento documentoEntidadBeneficiaria,
        UUID idDonante
    ) {
        this.categoria = categoria;
        this.cantidadBienes = cantidadBienes;
        this.fechaDonacion = fechaDonacion;
        this.estadoDonacion = estadoDonacion;
        this.documentoEntidadBeneficiaria = documentoEntidadBeneficiaria;
        this.idDonante = idDonante;
    }

    public UUID getIdDonante() {
        return idDonante;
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
