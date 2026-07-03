package com.logistica.servicio_logistica.models;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Entrega {

    private Long id;
    private Date fechaEntrega;

    /**
     * Camión asignado a esta entrega. Es null hasta que GestorRuta.generarRutas()
     * arme las rutas del día y le asigne un camión.
     */
    private Camion camion;

    private Direccion direccion;

    /**
     * Ids de las donaciones (administradas por servicio-donaciones-y-donantes)
     * que forman parte de esta entrega. Este servicio no tiene acceso a las
     * clases de dominio de ese servicio, por lo que solo se guarda la
     * referencia por id en vez del objeto completo.
     */
    private List<Long> carga;

    private List<EstadoEntrega> historialEstadoEntrega;

    public Entrega(Long id, Date fechaEntrega, Camion camion, Direccion direccion,
                   List<Long> carga) {
        this.id = id;
        this.fechaEntrega = fechaEntrega;
        this.camion = camion;
        this.direccion = direccion;
        this.carga = carga != null ? carga : new ArrayList<>();
        this.historialEstadoEntrega = new ArrayList<>();
        this.historialEstadoEntrega.add(new EstadoEntrega(new Date(), TipoEstadoEntrega.PENDIENTE));
    }

    public void modificarEstado(TipoEstadoEntrega nuevoEstado) {
        this.historialEstadoEntrega.add(new EstadoEntrega(new Date(), nuevoEstado));
    }

    public TipoEstadoEntrega getEstadoActual() {
        return this.historialEstadoEntrega.get(this.historialEstadoEntrega.size() - 1).getTipoEstado();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Date getFechaEntrega() { return fechaEntrega; }
    public void setFechaEntrega(Date fechaEntrega) { this.fechaEntrega = fechaEntrega; }

    public Camion getCamion() { return camion; }
    public void setCamion(Camion camion) { this.camion = camion; }

    public Direccion getDireccion() { return direccion; }
    public void setDireccion(Direccion direccion) { this.direccion = direccion; }

    public List<Long> getCarga() { return carga; }
    public void setCarga(List<Long> carga) { this.carga = carga; }

    public List<EstadoEntrega> getHistorialEstadoEntrega() { return historialEstadoEntrega; }
    public void setHistorialEstadoEntrega(List<EstadoEntrega> historialEstadoEntrega) {
        this.historialEstadoEntrega = historialEstadoEntrega;
    }
}
