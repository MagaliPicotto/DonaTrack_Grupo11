package com.donaciones.serviciodonacionesydonantes.dto;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class DonacionDto {

    private int id;
    private int idDonante;          // para referenciar al donante 
    private LocalDate fecha;
    private String descripcion;
    private List<Integer> idsBienes; // ids de los bienes donados
    private String estado;           // En Deposito, Asignada, Entregada, etc.

    public DonacionDto() {
        this.idsBienes = new ArrayList<>();
    }

    public DonacionDto(int id, int idDonante, LocalDate fecha, String descripcion,
                       List<Integer> idsBienes, String estado) {
        this.id = id;
        this.idDonante = idDonante;
        this.fecha = fecha;
        this.descripcion = descripcion;
        this.idsBienes = idsBienes != null ? idsBienes : new ArrayList<>();
        this.estado = estado;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public int getIdDonante() { return idDonante; }
    public void setIdDonante(int idDonante) { this.idDonante = idDonante; }

    public LocalDate getFecha() { return fecha; }
    public void setFecha(LocalDate fecha) { this.fecha = fecha; }

    public String getDescripcion() { return descripcion; }
    public void setDescripcion(String descripcion) { this.descripcion = descripcion; }

    public List<Integer> getIdsBienes() { return idsBienes; }
    public void setIdsBienes(List<Integer> idsBienes) { this.idsBienes = idsBienes; }

    public String getEstado() { return estado; }
    public void setEstado(String estado) { this.estado = estado; }
}
