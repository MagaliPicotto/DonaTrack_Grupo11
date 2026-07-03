package com.logistica.servicio_logistica.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.models.Ruta;
import com.logistica.servicio_logistica.models.TipoEstadoEntrega;

@Service
public class GestorRuta {

    private List<Ruta> rutas;
    private List<Ruta> rutasDelDia;
    private final GestorEntregas gestorEntregas;

    public GestorRuta(GestorEntregas gestorEntregas) {
        this.rutas = new ArrayList<>();
        this.rutasDelDia = new ArrayList<>();
        this.gestorEntregas = gestorEntregas;
    }

    /**
     * Genera las rutas del día a partir de las entregas pendientes y los
     * camiones disponibles en {@link GestorEntregas}.
     *
     * TODO: pendiente de implementación.
     */
    public void generarRutas() {
        throw new UnsupportedOperationException("generarRutas() todavía no está implementado");
    }

    public void iniciarRuta(String patente) {
        Ruta ruta = this.rutas.stream()
                .filter(r -> r.getCamion() != null && patente.equals(r.getCamion().getPatente()))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "No se encontró una ruta para el camión con patente: " + patente));

        for (Entrega entrega : ruta.getEntregas()) {
            entrega.modificarEstado(TipoEstadoEntrega.EN_TRASLADO);
        }

        if (!this.rutasDelDia.contains(ruta)) {
            this.rutasDelDia.add(ruta);
        }
    }

    public Entrega proximaEntrega(int idRuta) {
        if (idRuta < 0 || idRuta >= this.rutas.size()) {
            throw new IllegalArgumentException("No se encontró la ruta con id: " + idRuta);
        }
        return this.rutas.get(idRuta).obtenerProximaEntrega();
    }

    public List<Ruta> getRutas() { return rutas; }
    public void setRutas(List<Ruta> rutas) { this.rutas = rutas; }

    public List<Ruta> getRutasDelDia() { return rutasDelDia; }
    public void setRutasDelDia(List<Ruta> rutasDelDia) { this.rutasDelDia = rutasDelDia; }

    public GestorEntregas getGestorEntregas() { return gestorEntregas; }
}
