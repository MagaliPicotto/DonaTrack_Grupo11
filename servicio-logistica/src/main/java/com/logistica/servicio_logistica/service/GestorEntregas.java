package com.logistica.servicio_logistica.service;

import java.util.ArrayList;
import java.util.List;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.models.Camion;
import com.logistica.servicio_logistica.models.Direccion;
import com.logistica.servicio_logistica.models.DonacionAsignada;
import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.models.TipoEstadoEntrega;
import com.logistica.servicio_logistica.request.CrearEntregaRequest;

@Service
public class GestorEntregas {
    private List<DonacionAsignada> donaciones;
    private List<Entrega> entregas;
    private List<Camion> camionesDisponibles;

    public GestorEntregas() {
        this.donaciones = new ArrayList<>();
        this.entregas = new ArrayList<>();
        this.camionesDisponibles = new ArrayList<>();
    }

    /**
     * Crea una nueva entrega a partir de camiones y donaciones ya asignadas.
     * No se expone como endpoint REST: se ejecuta de forma interna, previo a
     * generar las rutas del día, en un horario de baja carga (madrugada).
     */
    public Entrega crearEntrega(CrearEntregaRequest request) {
        Camion camion = buscarCamion(request.getPatenteCamion());

        Entrega nuevaEntrega = new Entrega(
                (long) (entregas.size() + 1),
                request.getFechaEntrega(),
                camion,
                request.getDireccion(),
                request.getCargaInicial()
        );
        this.entregas.add(nuevaEntrega);
        return nuevaEntrega;
    }

    public void asignarDestinos(Direccion destino) {
        // TODO: implementar lógica de asignación de destinos a donaciones pendientes
    }

    /**
     * Registra en el pool de donaciones asignadas las donaciones que ya fueron
     * decididas para traslado. Estos datos son provistos por quien invoca este
     * método a partir de la información obtenida del servicio externo de
     * donaciones (servicio-donaciones-y-donantes).
     */
    public void agregarDonaciones(List<DonacionAsignada> nuevasDonaciones) {
        if (nuevasDonaciones == null) {
            return;
        }
        this.donaciones.addAll(nuevasDonaciones);
    }

    public void agregarDonacion(Long idDonacion, Long idEntrega) {
        Entrega entrega = buscarEntregaPorId(idEntrega);
        entrega.agregarDonacion(idDonacion);
    }

    public Entrega buscarEntregaPorId(Long idEntrega) {
        return entregas.stream()
                .filter(e -> e.getId().equals(idEntrega))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró la entrega con id: " + idEntrega));
    }

    public Camion buscarCamion(String patente) {
        return camionesDisponibles.stream()
                .filter(c -> c.getPatente().equals(patente))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("No se encontró el camión con patente: " + patente));
    }

    public void agregarCamion(Camion camion) {
        this.camionesDisponibles.add(camion);
    }

    public void eliminarCamion(String patente) {
        camionesDisponibles.removeIf(c -> c.getPatente().equals(patente));
    }

    public void actualizarEstadoEntrega(Long idEntrega, String nuevoEstado) {
        Entrega entrega = buscarEntregaPorId(idEntrega);
        TipoEstadoEntrega tipoEstado;
        try {
            tipoEstado = TipoEstadoEntrega.valueOf(nuevoEstado);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Estado de entrega inválido: " + nuevoEstado);
        }
        entrega.modificarEstado(tipoEstado);
    }

    public List<Entrega> getEntregas() { return this.entregas; }

    public List<DonacionAsignada> getDonaciones() { return this.donaciones; }

    public List<Camion> getCamionesDisponibles() { return this.camionesDisponibles; }
}
