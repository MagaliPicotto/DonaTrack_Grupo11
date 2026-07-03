package com.logistica.servicio_logistica.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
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
     * Disparador nocturno (horario de baja carga): arma primero las entregas
     * del día siguiente a partir de las donaciones asignadas y, a
     * continuación, genera las rutas del día para esas entregas. El horario
     * es ajustable; 2 AM es un valor por defecto razonable.
     */
    @Scheduled(cron = "0 0 2 * * *")
    public void generarEnviosYRutasNocturnas() {
        gestorEntregas.crearEntregas();
        generarRutas();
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

    /**
     * Inicia la ruta del camión con la patente indicada: marca todas sus
     * entregas como EN_TRASLADO y devuelve el primer destino que le
     * corresponde al transportista.
     */
    public Entrega iniciarRuta(String patente) {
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

        return ruta.obtenerProximaEntrega();
    }

    public Entrega proximaEntrega(int idRuta) {
        if (idRuta < 0 || idRuta >= this.rutas.size()) {
            throw new IllegalArgumentException("No se encontró la ruta con id: " + idRuta);
        }
        return this.rutas.get(idRuta).obtenerProximaEntrega();
    }

    /**
     * Flujo del transportista: informa el resultado de una entrega (ENTREGADA
     * o NO_RECIBIDA) y devuelve directamente la próxima entrega pendiente de
     * la misma ruta (o null si ya no quedan).
     */
    public Entrega informarResultadoEntrega(int idRuta, Long idEntrega, String resultado) {
        this.gestorEntregas.actualizarEstadoEntrega(idEntrega, resultado);
        return proximaEntrega(idRuta);
    }

    public List<Ruta> getRutas() { return rutas; }
    public void setRutas(List<Ruta> rutas) { this.rutas = rutas; }

    public List<Ruta> getRutasDelDia() { return rutasDelDia; }
    public void setRutasDelDia(List<Ruta> rutasDelDia) { this.rutasDelDia = rutasDelDia; }

    public GestorEntregas getGestorEntregas() { return gestorEntregas; }
}
