package com.logistica.servicio_logistica.camion.services;

import java.util.List;

import com.logistica.servicio_logistica.camion.models.Camion;


public class GestorCamiones{

private List<Camion> camiones;

        public GestorCamiones(List<Camion> camiones) {
            this.camiones = camiones;
        }

        public List<Camion> buscarCamionesDisponibles() {
            return camiones.stream()
                    .filter(Camion::estaDisponible)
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
        public void setCamiones(List<Camion> camiones) { this.camiones = camiones; }
    }