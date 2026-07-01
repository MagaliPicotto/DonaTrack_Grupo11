package com.donaciones.serviciodonacionesydonantes.logistica.models;

public class Camion {

    private int patente;
    private Capacidad capacidad;
    private EstadoEntrega estado;

    public Camion(int patente, Capacidad capacidad) {
        this.patente = patente;
        this.capacidad = capacidad;
        this.estado = EstadoEntrega.PENDIENTE;
    }

    public void setEstado(EstadoEntrega estado) {
        this.estado = estado;
    }

    public void iniciarRuta() {
        this.estado = EstadoEntrega.EN_TRASLADO;
    }

    public int getPatente() { return patente; }
    public void setPatente(int patente) { this.patente = patente; }

    public Capacidad getCapacidad() { return capacidad; }
    public void setCapacidad(Capacidad capacidad) { this.capacidad = capacidad; }

    public EstadoEntrega getEstado() { return estado; }
}