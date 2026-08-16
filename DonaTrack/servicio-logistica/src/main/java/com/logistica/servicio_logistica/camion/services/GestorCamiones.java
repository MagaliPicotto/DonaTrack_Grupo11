package com.logistica.servicio_logistica.camion.services;

import java.util.List;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.camion.models.Camion;

@Service
public class GestorCamiones{
    private final List<Camion> camiones;

    public GestorCamiones(List<Camion> camiones) {
        this.camiones = camiones;
    }

    public List<Camion> buscarCamionesDisponibles() {
        return this.camiones.stream()
                .filter(camion -> camion.estaDisponible())
                .toList();
    }

    public Camion buscarCamion(String patente) {
        return camiones.stream()
                .filter(c -> c.getPatente().equalsIgnoreCase(patente))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró camión con patente: " + patente));
    }

    public void agregarCamion(Camion camion) {
        this.camiones.add(camion);
    }

    public void eliminarCamion(String patente) {
        camiones.removeIf(c -> c.getPatente().equalsIgnoreCase(patente));
    }

    public List<Camion> getCamiones() { return camiones; }
}