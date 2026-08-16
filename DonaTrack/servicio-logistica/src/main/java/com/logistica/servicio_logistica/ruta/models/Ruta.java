package com.logistica.servicio_logistica.ruta.models;

import java.time.LocalDate;
import java.util.List;

import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.EstadoEntrega;

public class Ruta {
    private Camion camion;
    private LocalDate fecha;
    private List<Entrega> entregas;
    private int proximaEntrega;

    public Ruta(Camion camion, LocalDate fecha, List<Entrega> entregas) {
        if (fecha == null) { fecha = LocalDate.now(); }

        this.camion = camion;
        this.fecha = fecha;
        this.entregas = entregas;
        this.proximaEntrega = 0;
    }

    public Camion getCamion() {
        return camion;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public List<Entrega> getEntregas() {
        return entregas;
    }

    public void setCamion(Camion camion) {
        this.camion = camion;
    }

    public void iniciar() {
        for (Entrega entrega : entregas) {
            entrega.setEstado(EstadoEntrega.EN_TRASLADO);
        }
    }

    public Entrega obtenerProximaEntrega() {
        if (proximaEntrega < entregas.size()) {
            Entrega entrega = entregas.get(proximaEntrega);
            proximaEntrega++;
            return entrega;
        } 
        
        else {
            return null; // No hay más entregas
        }
    }
}
