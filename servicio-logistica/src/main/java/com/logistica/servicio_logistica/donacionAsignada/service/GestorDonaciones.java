package com.logistica.servicio_logistica.donacionAsignada.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.donacionAsignada.repository.HistorialDonacionesRepository;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.donacionAsignada.models.HistorialDonaciones;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.conexiones.GeocodeClient;
import com.logistica.servicio_logistica.conexiones.dtos.RespuestaGeocode;

@Service
public class GestorDonaciones {
    private final List<DonacionAsignada> donacionesParaEntregar;
    private final HistorialDonacionesRepository historialDonacionesRepository;
    private final GestorEntregas gestorEntregas;
    private final GeocodeClient geocodeClient;

    public GestorDonaciones(GestorEntregas gestorEntregas, GeocodeClient geocodeClient,
            HistorialDonacionesRepository historialDonacionesRepository) {

        this.donacionesParaEntregar = new ArrayList<>();
        this.historialDonacionesRepository = historialDonacionesRepository;
        this.gestorEntregas = gestorEntregas;
        this.geocodeClient = geocodeClient;
    }

    public void agregarDonacion(DonacionAsignada donacion) {
        Direccion direccion = donacion.getDireccion();
        RespuestaGeocode coordenadas = this.geocodeClient.obtenerCoordenadas(direccion.formatearDireccion());
        
        direccion.setLatitud(coordenadas.latitud());
        direccion.setLongitud(coordenadas.longitud());

        this.donacionesParaEntregar.add(donacion);
    }

    public List<Entrega> cargarDonacionesParaEntregar() {
        Map<String, List<DonacionAsignada>> donacionesAgrupadas = agruparDonacionesPorDireccion();
        List<Entrega> entregasGeneradas = new ArrayList<>();

        for (Map.Entry<String, List<DonacionAsignada>> entry : donacionesAgrupadas.entrySet()) {
            Direccion direccion = entry.getValue().get(0).getDireccion();
            List<DonacionAsignada> donaciones = entry.getValue();

            entregasGeneradas.add(this.gestorEntregas.agregarEntrega(donaciones, direccion));
            this.guardarHistorial(donaciones);
        }

        this.donacionesParaEntregar.clear();
        return entregasGeneradas;
    }

    private Map<String, List<DonacionAsignada>> agruparDonacionesPorDireccion() {
        return donacionesParaEntregar.stream()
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