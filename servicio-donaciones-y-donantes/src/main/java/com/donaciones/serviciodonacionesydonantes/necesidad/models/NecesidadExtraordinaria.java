package com.donaciones.serviciodonacionesydonantes.necesidad.models;

import java.time.LocalDate;
import java.util.UUID;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;
import com.donaciones.serviciodonacionesydonantes.categoria.models.Subcategoria;

public class NecesidadExtraordinaria extends Necesidad {
    private final String situacion;
    private float cantidadSolicitada;

    public NecesidadExtraordinaria(UUID id, Subcategoria subcategoria, String descripcion, float cantidadSolicitada,
            String situacion, GestorAsignacion gestorAsignacion) {
        super(id, subcategoria, descripcion, gestorAsignacion);
        this.situacion = situacion;
        setCantidadSolicitada(cantidadSolicitada);
    }

    @Override
    public float cantidadCubierta() {
        return cantidadAsignada(null, null);
    }

    @Override
    public float getCantidadSolicitada() {
        return this.cantidadSolicitada;
    }

    public void setCantidadSolicitada(float cantidadSolicitada) {
        validarCantidad(cantidadSolicitada);
        this.cantidadSolicitada = cantidadSolicitada;
    }

    @Override
    public boolean estaSatisfecha() {
        return cantidadCubierta() >= this.cantidadSolicitada;
    }

    @Override
    public boolean esElegible(LocalDate hoy) {
        return this.activa;
    }

    @Override
    public void reactivar() {
        this.activa = true;
    }

    public String getSituacion() {
        return this.situacion;
    }
}
