package com.logistica.servicio_logistica.ruta.services;

import com.logistica.servicio_logistica.ruta.models.Ruta;
import java.util.List;
import java.util.ArrayList;
import java.time.LocalDate;

import org.springframework.stereotype.Service;

@Service
public class GestorRuta {
    private List<Ruta> rutas;

    public GestorRuta() {
        this.rutas = new ArrayList<>();
    }

    public void agregarRuta(Ruta ruta) {
        rutas.add(ruta);
    }

    public void agregarVariasRutas(List<Ruta> nuevasRutas) {
        rutas.addAll(nuevasRutas);
    }

    public Ruta obtenerRuta(String patente, LocalDate fecha) {
        for (Ruta ruta : rutas) {
            if (ruta.getCamion().getPatente().equals(patente) && ruta.getFecha().equals(fecha)) {
                return ruta;
            }
        }

        throw new RuntimeException("No se encontró la ruta para el camión con patente " + patente + " en la fecha " + fecha);
    }
}
