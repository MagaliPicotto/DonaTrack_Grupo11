package com.logistica.servicio_logistica.entrega.models;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import org.springframework.data.mongodb.core.mapping.Field;


@Document(collection = "entregas")
public class Entrega {

    @Id
    private String id;

    @Field("fecha_entrega")
    private LocalDate fechaEntrega;

    @Field("carga")
    private  List<DonacionAsignada> carga;

    @Field("estados_entrega")
    private  List<EstadoEntrega> estadosEntrega;

    @Field("direccion_entrega")
    private  Direccion direccionEntrega;

    @Field("fotos")
    private List<String> fotos = new ArrayList<>();

    @Field("patente_camion")
    private String patenteCamion;

    @Field("cuadrante")
    private Integer cuadrante;

    @Field("enrutada")
    private boolean enrutada;

    public Entrega() {
        this.estadosEntrega = new ArrayList<>();
        this.carga = new ArrayList<>();
        this.direccionEntrega = null;
    }

    public Entrega(List<DonacionAsignada> carga, Direccion direccionEntrega, Integer cuadrante) {
        this.fechaEntrega = null;
        this.carga = carga;
        this.estadosEntrega = new ArrayList<>();
        this.fotos = new ArrayList<>();
        this.direccionEntrega = direccionEntrega;
        this.cuadrante = cuadrante;

        // Agregar el estado inicial de la entrega como pendiente
        EstadoEntrega estadoInicial = new EstadoEntrega(Estado.PENDIENTE);
        this.estadosEntrega.add(estadoInicial);
    }

    
     public String getId() {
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

    public List<String> getFotos() {
        return this.fotos;
    }

    public LocalDate getFechaUltimoEstado() {
        if (this.estadosEntrega.isEmpty()) {
            return null;
        }

        return this.estadosEntrega.get(this.estadosEntrega.size() - 1).getFecha();
    }

    public String getPatenteCamion() {
        return this.patenteCamion;
    }

    public Estado getEstadoActual() {
        if (this.estadosEntrega.isEmpty()) {
            return null;
        }

        return this.estadosEntrega.get(this.estadosEntrega.size() - 1).getEstado();
    }

    public Integer getCuadrante() {
        return this.cuadrante;
    }

    private void setEstado(Estado nuevoEstado) {
        EstadoEntrega estado = new EstadoEntrega(nuevoEstado);
        this.estadosEntrega.add(estado);
    }

    public void iniciarTraslado(String patenteCamion) {
        this.patenteCamion = patenteCamion;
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
        this.patenteCamion = null;
    }

    public void agregarFotos(List<String> pathsFotos) {
        this.fotos.addAll(pathsFotos);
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

    public float calcularVolumen() {
        float volumenTotal = 0;
        for (DonacionAsignada donacion : this.carga) {
            volumenTotal += donacion.getVolumen();
        }

        return volumenTotal;
    }

    public float calcularPeso() {
        float pesoTotal = 0;
        for (DonacionAsignada donacion : this.carga) {
            pesoTotal += donacion.getPeso();
        }

        return pesoTotal;
    }

    public float calcularAltura() {
        float alturaMaxima = 0;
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
