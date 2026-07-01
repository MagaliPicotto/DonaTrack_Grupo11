package com.donaciones.serviciodonacionesydonantes.logistica.models;

import java.util.Date;
import java.util.List;

public class Ruta {

    private Camion camion;
    private Date fecha;
    private List<Entrega> entregas;

    public Ruta(Camion camion, Date fecha, List<Entrega> entregas) {
        this.camion = camion;
        this.fecha = fecha;
        this.entregas = entregas;
    }

    public Camion getCamion() { return camion; }
    public void setCamion(Camion camion) { this.camion = camion; }

    public Date getFecha() { return fecha; }
    public void setFecha(Date fecha) { this.fecha = fecha; }

    public List<Entrega> getEntregas() { return entregas; }
    public void setEntregas(List<Entrega> entregas) { this.entregas = entregas; }
}