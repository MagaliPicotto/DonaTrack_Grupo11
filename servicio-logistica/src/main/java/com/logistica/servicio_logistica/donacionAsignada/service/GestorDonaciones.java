package com.logistica.servicio_logistica.donacionAsignada.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.donacionAsignada.models.HistorialDonaciones;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;

@Service
public class GestorDonaciones {
    private final List<DonacionAsignada> donacionesParaEntregar;
    private final List<HistorialDonaciones> historialDonaciones;
    private final GestorEntregas gestorEntregas;

    public GestorDonaciones(GestorEntregas gestorEntregas) {
        this.donacionesParaEntregar = new ArrayList<>();
        this.historialDonaciones = new ArrayList<>();
        this.gestorEntregas = gestorEntregas;
    }

    public void agregarDonacion(DonacionAsignada donacion) {
        this.donacionesParaEntregar.add(donacion);
    }

    public void cargarDonacionesParaEntregar() {
        Map<String, List<DonacionAsignada>> donacionesAgrupadas = agruparDonacionesPorDireccion();

        for (Map.Entry<String, List<DonacionAsignada>> entry : donacionesAgrupadas.entrySet()) {
            Direccion direccion = entry.getValue().get(0).getDireccionAsignada();
            List<DonacionAsignada> donaciones = entry.getValue();

            Entrega entrega = new Entrega(donaciones, direccion);
            this.gestorEntregas.agregarEntrega(entrega);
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