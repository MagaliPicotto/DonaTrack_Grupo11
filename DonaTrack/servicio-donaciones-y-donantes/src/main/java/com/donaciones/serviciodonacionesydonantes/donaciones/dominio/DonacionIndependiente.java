package com.donaciones.serviciodonacionesydonantes.donaciones.dominio;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.donaciones.serviciodonacionesydonantes.bien.models.Bien;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

public class DonacionIndependiente {
    private Integer id;
    private List<Bien> bienes;
    private Donacion donacion;
    private CriterioSegmentacion criterio;
    private Necesidad necesidad;
    private LocalDate fechaAsignacion;
    private TipoEstadoDonacion estado;
    private LocalDate fechaUltimaModificacion;
    private String usuarioUltimaModificacion;
    private List<EstadoDonacion> historialEstados;

    public DonacionIndependiente(
        Integer id,
        List<Bien> bienes,
        Donacion donacion,
        CriterioSegmentacion criterio,
        Necesidad necesidad,
        LocalDate fechaAsignacion,
        TipoEstadoDonacion estado
    ) {
        this.id = id;
        this.bienes = bienes != null ? bienes : new ArrayList<>();
        this.donacion = donacion;
        this.criterio = criterio;
        this.necesidad = necesidad;
        this.fechaAsignacion = fechaAsignacion;
        this.estado = estado != null ? estado : TipoEstadoDonacion.EN_DEPOSITO;
        this.historialEstados = new ArrayList<>();
        this.historialEstados.add(new EstadoDonacion(LocalDate.now(), this.estado));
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

    public Necesidad getNecesidad() {
        return this.necesidad;
    }

    public void setNecesidad(Necesidad necesidad) {
        this.necesidad = necesidad;
    }

    public LocalDate getFechaAsignacion() {
        return this.fechaAsignacion;
    }

    public void setFechaAsignacion(LocalDate fechaAsignacion) {
        this.fechaAsignacion = fechaAsignacion;
    }

    public TipoEstadoDonacion getEstado() {
        return this.estado;
    }

    public void setEstado(TipoEstadoDonacion estado) {
        this.cambiarEstado(estado);
    }

    public LocalDate getFechaUltimaModificacion() {
        return this.fechaUltimaModificacion;
    }

    public void setFechaUltimaModificacion(LocalDate fechaUltimaModificacion) {
        this.fechaUltimaModificacion = fechaUltimaModificacion;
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

    public boolean asignado() {
        return this.estado == TipoEstadoDonacion.ASIGNADO;
    }

    public EstadoDonacion cambiarEstado(TipoEstadoDonacion nuevoEstado) {
        this.estado = nuevoEstado;
        this.fechaUltimaModificacion = LocalDate.now();

        EstadoDonacion nuevoHistorial = new EstadoDonacion(
            this.fechaUltimaModificacion,
            nuevoEstado
        );
        this.historialEstados.add(nuevoHistorial);

        return nuevoHistorial;
    }

    public void asignar(Necesidad necesidad) {
        this.necesidad = necesidad;
        this.fechaAsignacion = LocalDate.now();
        this.cambiarEstado(TipoEstadoDonacion.ASIGNADO);
    }
}
