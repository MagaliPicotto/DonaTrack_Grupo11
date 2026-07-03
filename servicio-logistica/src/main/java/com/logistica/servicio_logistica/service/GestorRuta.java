package com.logistica.servicio_logistica.service;

import java.util.ArrayList;
import java.util.Date;
import java.util.Iterator;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.models.Camion;
import com.logistica.servicio_logistica.models.DonacionAsignada;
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

    @Scheduled(cron = "0 0 2 * * *")
    public void generarEnviosYRutasNocturnas() {
        gestorEntregas.crearEntrega();
        generarRutas();
    }

    /**
     * Genera las rutas del día asignando camiones a las entregas pendientes
     * según la capacidad disponible de cada uno.
     */
    public void generarRutas() {
        List<Entrega> entregasPendientes = gestorEntregas.getEntregas().stream()
                .filter(e -> e.getCamion() == null)
                .filter(e -> e.getEstadoActual() == TipoEstadoEntrega.PENDIENTE)
                .toList();

        if (entregasPendientes.isEmpty()) {
            return;
        }

        List<Camion> camiones = gestorEntregas.getCamionesDisponibles();
        if (camiones.isEmpty()) {
            throw new IllegalStateException("No hay camiones disponibles para generar rutas");
        }

        List<Entrega> pendientes = new ArrayList<>(entregasPendientes);
        Date fechaRuta = entregasPendientes.get(0).getFechaEntrega();

        for (Camion camion : camiones) {
            if (pendientes.isEmpty()) {
                break;
            }

            List<Entrega> entregasRuta = new ArrayList<>();
            int volumenUsado = 0;
            int alturaUsada = 0;
            int cargaUsada = 0;

            Iterator<Entrega> iterador = pendientes.iterator();
            while (iterador.hasNext()) {
                Entrega entrega = iterador.next();
                int volumenEntrega = 0;
                int alturaEntrega = 0;
                int cargaEntrega = 0;

                for (DonacionAsignada donacion : entrega.getCarga()) {
                    volumenEntrega += donacion.getVolumen();
                    alturaEntrega += donacion.getAltura();
                    cargaEntrega += donacion.getCarga();
                }

                boolean cabeEnCamion = volumenUsado + volumenEntrega <= camion.getVolumen()
                        && alturaUsada + alturaEntrega <= camion.getAltura()
                        && cargaUsada + cargaEntrega <= camion.getCarga();

                if (entregasRuta.isEmpty() || cabeEnCamion) {
                    entrega.setCamion(camion);
                    entregasRuta.add(entrega);
                    volumenUsado += volumenEntrega;
                    alturaUsada += alturaEntrega;
                    cargaUsada += cargaEntrega;
                    iterador.remove();
                }
            }

            if (!entregasRuta.isEmpty()) {
                this.rutas.add(new Ruta(camion, fechaRuta, entregasRuta));
            }
        }

        if (!pendientes.isEmpty()) {
            throw new IllegalStateException(
                    "No se pudieron asignar todas las entregas pendientes con los camiones disponibles");
        }
    }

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
