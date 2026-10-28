package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.util.UUID;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

public class DonacionIndependiente {
    private UUID id;
    private List<Bien> bienes;
    private Donacion donacion;
    private String usuarioUltimaModificacion;
    private List<EstadoDonacion> historialEstados;

    public DonacionIndependiente(
        UUID id,
        List<Bien> bienes,
        Donacion donacion,
        String usuarioUltimaModificacion,
        List<EstadoDonacion> historialEstados
    ) {
        this.id = id != null ? id : UUID.randomUUID();
        this.bienes = bienes != null ? bienes : new ArrayList<>();
        this.donacion = donacion;
        this.usuarioUltimaModificacion = usuarioUltimaModificacion;
        this.historialEstados = historialEstados != null ? historialEstados : new ArrayList<>();

        if (this.historialEstados.isEmpty()) {
            LocalDate fechaInicial = donacion != null && donacion.getFecha() != null
                ? donacion.getFecha()
                : LocalDate.now();
            this.historialEstados.add(new EnDeposito(fechaInicial.atStartOfDay()));
        }
    }

    public UUID getId() {
        return this.id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public List<Bien> getBienes() {
        return this.bienes;
    }

    public void setBienes(List<Bien> bienes) {
        this.bienes = bienes;
    }

    public Donacion getDonacion() {
        return this.donacion;
    }

    public void setDonacion(Donacion donacion) {
        this.donacion = donacion;
    }

    public Subcategoria getSubcategoria() {
        Bien bien = bienDeReferencia();
        return bien == null ? null : bien.getSubCategoria();
    }

    public LocalDate getFechaVencimiento() {
        if (bienDeReferencia() instanceof BienPerecedero perecedero) {
            return perecedero.getFechaVencimiento();
        }
        return null;
    }

    /** La fecha vive en {@link Donacion}; se expone acá solo por comodidad. */
    public LocalDate getFecha() {
        return this.donacion == null ? null : this.donacion.getFecha();
    }

    public String getUsuarioUltimaModificacion() {
        return this.usuarioUltimaModificacion;
    }

    public void setUsuarioUltimaModificacion(String usuarioUltimaModificacion) {
        this.usuarioUltimaModificacion = usuarioUltimaModificacion;
    }

    public List<EstadoDonacion> getHistorialEstados() {
        return this.historialEstados;
    }

    public void setHistorialEstados(List<EstadoDonacion> historialEstados) {
        this.historialEstados = historialEstados != null ? historialEstados : new ArrayList<>();
    }

    public float cantidadTotal() {
        return (float) bienes.stream().mapToDouble(bien -> bien.getCantidad()).sum();
    }

    private Bien bienDeReferencia() {
        if (bienes == null || bienes.isEmpty()) {
            return null;
        }
        return bienes.get(0);
    }

    public EstadoDonacion estadoActual() {
        return this.historialEstados.get(this.historialEstados.size() - 1);
    }

    public boolean asignado() {
        return this.estadoActual() instanceof Asignado;
    }

    EstadoDonacion agregarEstado(EstadoDonacion nuevoEstado) {
        this.historialEstados.add(nuevoEstado);
        return nuevoEstado;
    }
}
