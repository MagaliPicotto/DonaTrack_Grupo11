package com.donaciones.serviciodonacionesydonantes.logistica.service;

import java.util.List;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.logistica.models.Ruta;

@Service
public class RutaService {

    private List<Ruta> rutas;
    private EntregaService gestorEntregas;

    public RutaService(List<Ruta> rutas, EntregaService gestorEntregas) {
        this.rutas = rutas;
        this.gestorEntregas = gestorEntregas;
    }

    private void generarRuta() {
        // TODO: implementar lógica
    }

    public List<Ruta> getRutas() { return rutas; }
    public void setRutas(List<Ruta> rutas) { this.rutas = rutas; }

    public EntregaService getGestorEntregas() { return gestorEntregas; }
    public void setGestorEntregas(EntregaService gestorEntregas) { this.gestorEntregas = gestorEntregas; }
}