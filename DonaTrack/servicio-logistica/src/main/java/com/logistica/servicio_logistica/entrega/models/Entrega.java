package com.logistica.servicio_logistica.entrega.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;

public class Entrega {
    private int id;
    private GestorEntregas gestor;
    private LocalDate fechaEntrega;
    private List<DonacionAsignada> carga;
    private List<EstadoEntrega> estadosEntrega;
    private String pathFotoConfirmacion;

    public Entrega(LocalDate fechaEntrega, List<DonacionAsignada> carga, GestorEntregas gestor) {
        this.gestor = gestor;
        this.id = gestor.getEntregas().size() + 1;
        this.fechaEntrega = fechaEntrega;
        this.carga = carga;
        this.estadosEntrega = new ArrayList<>();
        this.pathFotoConfirmacion = null;
    }

    public int getId() {
        return id;
    }

    public LocalDate getFechaEntrega() {
        return fechaEntrega;
    }

    public List<DonacionAsignada> getCarga() {
        return carga;
    }

    public List<EstadoEntrega> getEstadosEntrega() {
        return estadosEntrega;
    }

    public String getPathFotoConfirmacion() {
        return pathFotoConfirmacion;
    }

    public void cargarFoto(String pathFoto) {
        this.pathFotoConfirmacion = pathFoto;
    }

    public void modificarEstadoEntrega(Estado estado) {
        EstadoEntrega nuevoEstado = new EstadoEntrega(estado);
        this.estadosEntrega.add(nuevoEstado);
    }

    public int calcularVolumen() {
        int volumenTotal = 0;
        for (DonacionAsignada donacion : carga) {
            volumenTotal += donacion.getVolumen();
        }

        return volumenTotal;
    }

    public int calcularPeso() {
        int pesoTotal = 0;
        for (DonacionAsignada donacion : carga) {
            pesoTotal += donacion.getCarga();
        }

        return pesoTotal;
    }

    public int calcularAltura() {
        int alturaMaxima = 0;
        for (DonacionAsignada donacion : carga) {
            if (donacion.getAltura() > alturaMaxima) {
                alturaMaxima = donacion.getAltura();
            }
        }

        return alturaMaxima;
    }

    public boolean estaParaEntregar() {
        if (estadosEntrega.isEmpty()) {
            return true; // Si no hay estados registrados, se considera que está pendiente de entrega
        }

        EstadoEntrega ultimoEstado = estadosEntrega.get(estadosEntrega.size() - 1);
        return ultimoEstado.getEstado().equals(Estado.PENDIENTE);
    }
}
