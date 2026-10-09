package com.logistica.servicio_logistica.entrega.services;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.entrega.models.Entrega;;

@Service
public class GestorEntregas {
    private final List<Entrega> entregas;
    private final SelectorCuadrante selectorCuadrante;

    public GestorEntregas(SelectorCuadrante selectorCuadrante) {
        this.entregas = new ArrayList<>();
        this.selectorCuadrante = selectorCuadrante;
    }

    public Entrega agregarEntrega(List<DonacionAsignada> carga, Direccion direccionEntrega) {
        Integer cuadrante = selectorCuadrante.seleccionarCuadrante(
            direccionEntrega.getLatitud(), direccionEntrega.getLongitud());
        Entrega entrega = new Entrega(carga, direccionEntrega, cuadrante);

        entregas.add(entrega);
        return entrega;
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

    public List<Entrega> buscarEntregasEnrutadas() {
        List<Entrega> entregasEnrutadas = new ArrayList<>();

        for (Entrega entrega : entregas) {
            if (entrega.isEnrutada()) {
                entregasEnrutadas.add(entrega);
            }
        }

        return entregasEnrutadas;
    }
}
