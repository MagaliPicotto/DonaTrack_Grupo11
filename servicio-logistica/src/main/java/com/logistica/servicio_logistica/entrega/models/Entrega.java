package com.logistica.servicio_logistica.entrega.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;

public class Entrega {
    private static final AtomicInteger CONTADOR_ID = new AtomicInteger(0);

    private final int id;
    private LocalDate fechaEntrega;
    private final List<DonacionAsignada> carga;
    private final List<EstadoEntrega> estadosEntrega;
    private final Direccion direccionEntrega;
    private String pathFotoConfirmacion;
    private Integer cuadrante;
    private boolean enrutada;

    public Entrega(List<DonacionAsignada> carga, Direccion direccionEntrega, Integer cuadrante) {
        this.id = CONTADOR_ID.incrementAndGet();
        this.fechaEntrega = null;
        this.carga = carga;
        this.estadosEntrega = new ArrayList<>();
        this.pathFotoConfirmacion = null;
        this.direccionEntrega = direccionEntrega;
        this.cuadrante = cuadrante;

        // Agregar el estado inicial de la entrega como pendiente
        EstadoEntrega estadoInicial = new EstadoEntrega(Estado.PENDIENTE);
        this.estadosEntrega.add(estadoInicial);
    }

    public int getId() {
        return this.id;
    }

    public LocalDate getFechaEntrega() {
        return this.fechaEntrega;
    }

    public List<DonacionAsignada> getCarga() {
        return this.carga;
    }

    public List<EstadoEntrega> getEstadosEntrega() {
        return this.estadosEntrega;
    }

    public Direccion getDireccionEntrega() {
        return this.direccionEntrega;
    }

    public String getPathFotoConfirmacion() {
        return this.pathFotoConfirmacion;
    }

    public Integer getCuadrante() {
        return this.cuadrante;
    }

    private void setEstado(Estado nuevoEstado) {
        EstadoEntrega estado = new EstadoEntrega(nuevoEstado);
        this.estadosEntrega.add(estado);
    }

    public void iniciarTraslado() {
        this.setEstado(Estado.EN_TRASLADO);
    }

    public void confirmarRecepcion() {
        this.setEstado(Estado.ENTREGADA);
        this.fechaEntrega = LocalDate.now();
    }

    // Al volver a pendiente deja de estar en una ruta, así entra en la próxima generación de rutas.
    public void marcarComoPendiente() {
        this.setEstado(Estado.PENDIENTE);
        this.enrutada = false;
    }

    public void cargarFoto(String pathFoto) {
        this.pathFotoConfirmacion = pathFoto;
    }

    public void marcarComoNoRecibida() {
        this.setEstado(Estado.NO_RECIBIDA);
    }

    public void setEnrutada(boolean enrutada) {
        this.enrutada = enrutada;
    }

    public boolean isEnrutada() {
        return this.enrutada;
    }

    public int calcularVolumen() {
        int volumenTotal = 0;
        for (DonacionAsignada donacion : this.carga) {
            volumenTotal += donacion.getVolumen();
        }

        return volumenTotal;
    }

    public int calcularPeso() {
        int pesoTotal = 0;
        for (DonacionAsignada donacion : this.carga) {
            pesoTotal += donacion.getPeso();
        }

        return pesoTotal;
    }

    public int calcularAltura() {
        int alturaMaxima = 0;
        for (DonacionAsignada donacion : this.carga) {
            if (donacion.getAltura() > alturaMaxima) {
                alturaMaxima = donacion.getAltura();
            }
        }

        return alturaMaxima;
    }

    public boolean estaParaEntregar() {
        if (this.estadosEntrega.isEmpty()) {
            return true; // Si no hay estados registrados, se considera que está pendiente de entrega
        }

        EstadoEntrega ultimoEstado = this.estadosEntrega.get(this.estadosEntrega.size() - 1);
        return ultimoEstado.getEstado().equals(Estado.PENDIENTE);
    }
}
