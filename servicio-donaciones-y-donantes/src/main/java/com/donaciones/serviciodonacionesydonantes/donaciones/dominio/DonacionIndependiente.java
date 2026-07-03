package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.bien.models.CriterioSegmentacion;

public class DonacionIndependiente {
    private Integer id;
    private List<Bien> bienes;
    private Donacion donacion;
    private CriterioSegmentacion criterio;
    private LocalDate fecha;
    private String usuarioUltimaModificacion;
    private List<EstadoDonacion> historialEstados;

    public DonacionIndependiente(
        Integer id,
        List<Bien> bienes,
        Donacion donacion,
        CriterioSegmentacion criterio,
        LocalDate fecha,
        String usuarioUltimaModificacion,
        List<EstadoDonacion> historialEstados
    ) {
        this.id = id;
        this.bienes = bienes != null ? bienes : new ArrayList<>();
        this.donacion = donacion;
        this.criterio = criterio;
        this.fecha = fecha != null ? fecha : LocalDate.now();
        this.usuarioUltimaModificacion = usuarioUltimaModificacion;
        this.historialEstados = historialEstados != null ? historialEstados : new ArrayList<>();

        if (this.historialEstados.isEmpty()) {
            this.historialEstados.add(new EstadoDonacion(this.fecha, TipoEstadoDonacion.EN_DEPOSITO));
        }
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

    public CriterioSegmentacion getCriterio() {
        return this.criterio;
    }

    public void setCriterio(CriterioSegmentacion criterio) {
        this.criterio = criterio;
    }

    public LocalDate getFecha() {
        return this.fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public TipoEstadoDonacion getEstado() {
        return this.historialEstados.get(this.historialEstados.size() - 1).getTipoEstado();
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
        return (float) bienes.stream().mapToDouble(Bien::getCantidad).sum();
    }

    public boolean asignado() {
        return this.getEstado() == TipoEstadoDonacion.ASIGNADO
            || this.getEstado() == TipoEstadoDonacion.LISTO_PARA_ENTREGAR
            || this.getEstado() == TipoEstadoDonacion.EN_TRASLADO
            || this.getEstado() == TipoEstadoDonacion.ENTREGADO;
    }

    public EstadoDonacion cambiarEstado(EstadoDonacion nuevoEstado) {
        this.historialEstados.add(nuevoEstado);
        return nuevoEstado;
    }
}
