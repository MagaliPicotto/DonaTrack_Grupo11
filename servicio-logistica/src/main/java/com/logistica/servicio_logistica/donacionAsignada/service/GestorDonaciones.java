package com.logistica.servicio_logistica.donacionAsignada.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.donacionAsignada.repository.DonacionPendienteRepository;
import com.logistica.servicio_logistica.donacionAsignada.repository.HistorialDonacionesRepository;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionPendiente;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.donacionAsignada.models.HistorialDonaciones;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.conexiones.CoordenadasConocidas;
import com.logistica.servicio_logistica.conexiones.GeocodeClient;
import com.logistica.servicio_logistica.conexiones.dtos.RespuestaGeocode;

@Service
public class GestorDonaciones {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(GestorDonaciones.class);
    // Las donaciones pendientes se guardan en Mongo hasta el job de las 22:00 para no perderlas si el servicio reinicia.
    private final DonacionPendienteRepository donacionesPendientesRepository;
    private final HistorialDonacionesRepository historialDonacionesRepository;
    private final GestorEntregas gestorEntregas;
    private final GeocodeClient geocodeClient;

    public GestorDonaciones(GestorEntregas gestorEntregas, GeocodeClient geocodeClient,
            HistorialDonacionesRepository historialDonacionesRepository,
            DonacionPendienteRepository donacionesPendientesRepository) {

        this.donacionesPendientesRepository = donacionesPendientesRepository;
        this.historialDonacionesRepository = historialDonacionesRepository;
        this.gestorEntregas = gestorEntregas;
        this.geocodeClient = geocodeClient;
    }

    public void agregarDonacion(DonacionAsignada donacion) {
        Direccion direccion = donacion.getDireccion();
        RespuestaGeocode coordenadas = coordenadas(direccion);
        
        direccion.setLatitud(coordenadas.latitud());
        direccion.setLongitud(coordenadas.longitud());

        this.donacionesPendientesRepository.save(new DonacionPendiente(donacion));
    }

    /**
     * Coordenadas de Google; si el geocoder falla (clave vencida, sin cuota, sin red), las aproximadas de la ciudad
     * para que la donación igual entre en una ruta. Si la ciudad tampoco se conoce, se propaga el error.
     */
    private RespuestaGeocode coordenadas(Direccion direccion) {
        try {
            return this.geocodeClient.obtenerCoordenadas(direccion.formatearDireccion());
        } catch (RuntimeException e) {
            return CoordenadasConocidas.aproximar(direccion)
                .map(aproximadas -> {
                    log.warn("Geocoder no disponible ({}): se usan las coordenadas aproximadas de {}, {}.",
                        e.getClass().getSimpleName(), direccion.getCiudad(), direccion.getProvincia());
                    return aproximadas;
                })
                .orElseThrow(() -> e);
        }
    }

    public List<Entrega> cargarDonacionesParaEntregar() {
        List<DonacionPendiente> pendientes = this.donacionesPendientesRepository.findAll();
        Map<String, List<DonacionAsignada>> donacionesAgrupadas = agruparDonacionesPorDireccion(pendientes);
        List<Entrega> entregasGeneradas = new ArrayList<>();

        for (Map.Entry<String, List<DonacionAsignada>> entry : donacionesAgrupadas.entrySet()) {
            Direccion direccion = entry.getValue().get(0).getDireccion();
            List<DonacionAsignada> donaciones = entry.getValue();

            entregasGeneradas.add(this.gestorEntregas.agregarEntrega(donaciones, direccion));
            this.guardarHistorial(donaciones);
        }

        // Solo se borran las que se procesaron: las que lleguen mientras corre el job quedan para la próxima carga.
        this.donacionesPendientesRepository.deleteAll(pendientes);
        return entregasGeneradas;
    }

    private Map<String, List<DonacionAsignada>> agruparDonacionesPorDireccion(List<DonacionPendiente> pendientes) {
        return pendientes.stream()
                .map(pendiente -> pendiente.getDonacion())
                .collect(Collectors.groupingBy(this::obtenerClaveDireccion));
    }

    private String obtenerClaveDireccion(DonacionAsignada donacion) {
        Direccion direccion = donacion.getDireccion();
        return direccion.getCalle() + " " + direccion.getNumero() + ", "
                + direccion.getCiudad() + ", " + direccion.getProvincia() + ", "
                + direccion.getPais() + ", " + direccion.getCodigoPostal();
    }

    private void guardarHistorial(List<DonacionAsignada> donaciones) {
        HistorialDonaciones historial = new HistorialDonaciones(donaciones);
        this.historialDonacionesRepository.save(historial);
    }

    public List<HistorialDonaciones> getHistorialDonaciones() {
        return historialDonacionesRepository.findAll();
    }
}