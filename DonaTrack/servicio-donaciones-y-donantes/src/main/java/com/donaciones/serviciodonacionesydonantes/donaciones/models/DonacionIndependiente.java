package com.donaciones.serviciodonacionesydonantes.donaciones.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.models.BienPerecedero;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

public class DonacionIndependiente {
    private Integer id;
    private List<Bien> bienes;
    private Donacion donacion;
    private LocalDate fecha;
    private String usuarioUltimaModificacion;
    private List<EstadoDonacion> historialEstados;

    public DonacionIndependiente(
        Integer id,
        List<Bien> bienes,
        Donacion donacion,
        LocalDate fecha,
        String usuarioUltimaModificacion,
        List<EstadoDonacion> historialEstados
    ) {
        this.id = id;
        this.bienes = bienes != null ? bienes : new ArrayList<>();
        this.donacion = donacion;
        this.fecha = fecha != null ? fecha : LocalDate.now();
        this.usuarioUltimaModificacion = usuarioUltimaModificacion;
        this.historialEstados = historialEstados != null ? historialEstados : new ArrayList<>();

        if (this.historialEstados.isEmpty()) {
            this.historialEstados.add(new EnDeposito(this.fecha));
        }

        this.buscarAsignacionesPosibles();
    }

    public Integer getId() {
        return this.id;
    }

    public void setId(Integer id) {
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

    public LocalDate getFecha() {
        return this.fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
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

    private EstadoDonacion estadoActual() {
        return this.historialEstados.get(this.historialEstados.size() - 1);
    }

    public boolean asignado() {
        return this.estadoActual().esAsignado();
    }

    private EstadoDonacion agregarEstado(EstadoDonacion nuevoEstado) {
        this.historialEstados.add(nuevoEstado);
        return nuevoEstado;
    }

    public EstadoDonacion marcarEnDeposito() {
        return agregarEstado(new EnDeposito(LocalDate.now()));
    }

    public EstadoDonacion marcarAsignado() {
        return agregarEstado(new Asignado(LocalDate.now()));
    }

    public EstadoDonacion marcarListoParaEntregar() {
        return agregarEstado(new ListoParaEntregar(LocalDate.now()));
    }

    public EstadoDonacion marcarEnTraslado() {
        return agregarEstado(new EnTraslado(LocalDate.now()));
    }

    public EstadoDonacion marcarEntregado() {
        return agregarEstado(new Entregado(LocalDate.now()));
    }

    public EstadoDonacion marcarEntregaFallida() {
        return agregarEstado(new EntregaFallida(LocalDate.now()));
    }

    public EstadoDonacion marcarVencido() {
        return agregarEstado(new Vencido(LocalDate.now()));
    }

    private void buscarAsignacionesPosibles() {
        new AsignacionesPosibles(this);
    }
}
