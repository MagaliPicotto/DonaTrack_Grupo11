package com.logistica.servicio_logistica.donacionAsignada.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.donacionAsignada.models.HistorialDonaciones;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.conexiones.GeocodeClient;
import com.logistica.servicio_logistica.conexiones.dtos.RespuestaGeocode;

@Service
public class GestorDonaciones {
    private final List<DonacionAsignada> donacionesParaEntregar;
    private final List<HistorialDonaciones> historialDonaciones;
    private final GestorEntregas gestorEntregas;
    private final GeocodeClient geocodeClient;

    public GestorDonaciones(GestorEntregas gestorEntregas, GeocodeClient geocodeClient) {
        this.donacionesParaEntregar = new ArrayList<>();
        this.historialDonaciones = new ArrayList<>();
        this.gestorEntregas = gestorEntregas;
        this.geocodeClient = geocodeClient;
    }

    public void agregarDonacion(DonacionAsignada donacion) {
        Direccion direccion = donacion.getDireccionAsignada();
        RespuestaGeocode coordenadas = this.geocodeClient.obtenerCoordenadas(direccion.formatearDireccion());
        
        direccion.setLatitud(coordenadas.latitud());
        direccion.setLongitud(coordenadas.longitud());

        this.donacionesParaEntregar.add(donacion);
    }

    public DonacionAsignada obtenerDonacion(Integer id) {
        return donacionesParaEntregar.stream()
                .filter(donacion -> Objects.equals(donacion.getId(), id))
                .findFirst()
                .orElse(null);
    }

    public void cargarDonacionesParaEntregar() {
        Map<String, List<DonacionAsignada>> donacionesAgrupadas = agruparDonacionesPorDireccion();

        for (Map.Entry<String, List<DonacionAsignada>> entry : donacionesAgrupadas.entrySet()) {
            Direccion direccion = entry.getValue().get(0).getDireccionAsignada();
            List<DonacionAsignada> donaciones = entry.getValue();

            this.gestorEntregas.agregarEntrega(donaciones, direccion);
            this.guardarHistorial(donaciones);
        }

        this.donacionesParaEntregar.clear();
    }

    private Map<String, List<DonacionAsignada>> agruparDonacionesPorDireccion() {
        return donacionesParaEntregar.stream()
                .collect(Collectors.groupingBy(this::obtenerClaveDireccion));
    }

    private String obtenerClaveDireccion(DonacionAsignada donacion) {
        Direccion direccion = donacion.getDireccionAsignada();
        return direccion.getCalle() + " " + direccion.getNumero() + ", "
                + direccion.getCiudad() + ", " + direccion.getProvincia() + ", "
                + direccion.getPais() + ", " + direccion.getCodigoPostal();
    }

    private void guardarHistorial(List<DonacionAsignada> donaciones) {
        HistorialDonaciones historial = new HistorialDonaciones(donaciones);
        this.historialDonaciones.add(historial);
    }
}