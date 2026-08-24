package com.logistica.servicio_logistica.entrega.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.entrega.models.Entrega;

@Service
public class GestorEntregas {
    private final List<Entrega> entregas;

    public GestorEntregas() {
        this.entregas = new ArrayList<>();
    }

    public void agregarEntrega(Entrega entrega) {
        entregas.add(entrega);
    }

    public List<Entrega> getEntregas() {
        return entregas;
    }

    public Entrega buscarEntregaPorId(int id) {
        for (Entrega entrega : entregas) {
            if (entrega.getId() == id) {
                return entrega;
            }
        }
        return null; // Retorna null si no se encuentra la entrega con el ID especificado
    }

    public List<Entrega> buscarEntregasPendientes() {
        List<Entrega> entregasPendientes = new ArrayList<>();

        for (Entrega entrega : entregas) {
            if (entrega.estaParaEntregar()) {
                entregasPendientes.add(entrega);
            }
        }

        return entregasPendientes;
    } 
}
