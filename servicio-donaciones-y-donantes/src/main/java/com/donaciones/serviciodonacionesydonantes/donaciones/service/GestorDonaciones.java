package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import java.util.UUID;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;

@Service
public class GestorDonaciones {

    private final ClienteServicioIncentivos clienteServicioIncentivos;
    private final List<Donacion> donaciones;
    private final List<DonacionIndependiente> donacionesIndependientes;

    public GestorDonaciones(ClienteServicioIncentivos clienteServicioIncentivos) {
        this.clienteServicioIncentivos = clienteServicioIncentivos;
        this.donaciones = new ArrayList<>();
        this.donacionesIndependientes = new ArrayList<>();
    }

    public void agregarDonacion(Donacion donacion) {
        donacion.segmentarDonacion();
        donaciones.add(donacion);

        if (donacion.getDonante() != null) {
            donacion.getDonante().agregarDonacion(donacion);
        }

        for (DonacionIndependiente donacionIndependiente : donacion.getSegmentaciones()) {
            donacionesIndependientes.add(donacionIndependiente);
        }
        // Las asignaciones posibles ya no se generan al momento de crear la donación:
        // se calculan en batch todas las noches (ver GeneradorAsignacionesPosibles).

        actualizarProgresoMisionDonante(donacion);
    }

    private void actualizarProgresoMisionDonante(Donacion donacion) {
        if (donacion.getDonante() == null || donacion.getDonante().getPersona() == null) {
            return;
        }

        Documento documento = donacion.getDonante().getPersona().getDocumento();
        if (documento == null || documento.getTipo() == null || documento.getDetalle() == null || documento.getDetalle().isBlank()) {
            return;
        }

        clienteServicioIncentivos.actualizarProgresoMision(documento.getTipo(), documento.getDetalle());
    }

    /** Las donaciones todavía viven en memoria: un Donante leído de la BD no trae su lista, se consulta acá. */
    public boolean donanteTieneDonaciones(Donante donante) {
        return donante != null && donaciones.stream()
            .anyMatch(donacion -> donacion.getDonante() != null
                && Objects.equals(donacion.getDonante().getId(), donante.getId()));
    }

    public List<DonacionIndependiente> obtenerTodasLasDonacionesIndependientes() {
        return List.copyOf(donacionesIndependientes);
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientes(
        Donante donante,
        LocalDate fechaDesde,
        LocalDate fechaHasta
    ) {
        return donacionesIndependientes.stream()
            .filter(donacionIndependiente -> perteneceAlDonante(donacionIndependiente, donante))
            .filter(donacionIndependiente -> fechaDentroDeRango(
                donacionIndependiente.getFecha(),
                fechaDesde,
                fechaHasta
            ))
            .toList();
    }

    public DonacionIndependiente buscarDonacionIndependiente(DonacionIndependiente donacion) {
        UUID idBuscado = donacion == null ? null : donacion.getId();
        return buscarDonacionIndependiente(idBuscado);
    }

    public DonacionIndependiente buscarDonacionIndependiente(UUID id) {
        return donacionesIndependientes.stream()
            .filter(donacionIndependiente -> Objects.equals(donacionIndependiente.getId(), id))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe la donacion independiente con id " + id
            ));
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientesPersona(
        Documento documento,
        LocalDate fechaDesde,
        LocalDate fechaHasta
    ) {
        return donacionesIndependientes.stream()
            .filter(donacionIndependiente -> perteneceALaPersona(donacionIndependiente, documento))
            .filter(donacionIndependiente -> fechaDentroDeRango(
                donacionIndependiente.getFecha(),
                fechaDesde,
                fechaHasta
            ))
            .toList();
    }

    private boolean perteneceAlDonante(DonacionIndependiente donacionIndependiente, Donante donante) {
        if (donante == null
            || donacionIndependiente.getDonacion() == null
            || donacionIndependiente.getDonacion().getDonante() == null) {
            return false;
        }

        return Objects.equals(donacionIndependiente.getDonacion().getDonante().getId(), donante.getId());
    }

    private boolean perteneceALaPersona(DonacionIndependiente donacionIndependiente, Documento documento) {
        if (documento == null) {
            return false;
        }

        Persona persona = obtenerPersonaReferencia(donacionIndependiente);
        if (persona == null || persona.getDocumento() == null) {
            return false;
        }

        return persona.getDocumento().getTipo() == documento.getTipo()
            && persona.getDocumento().getDetalle() != null
            && persona.getDocumento().getDetalle().equalsIgnoreCase(documento.getDetalle());
    }

    private Persona obtenerPersonaReferencia(DonacionIndependiente donacionIndependiente) {
        if (donacionIndependiente.getDonacion() == null
            || donacionIndependiente.getDonacion().getDonante() == null) {
            return null;
        }

        Persona personaDonante = donacionIndependiente.getDonacion().getDonante().getPersona();

        if (personaDonante instanceof PersonaHumana) {
            return personaDonante;
        }

        if (personaDonante instanceof PersonaJuridica) {
            return donacionIndependiente.getDonacion().getRepresentante();
        }

        return null;
    }

    private boolean fechaDentroDeRango(LocalDate fecha, LocalDate fechaDesde, LocalDate fechaHasta) {
        if (fechaDesde == null && fechaHasta == null) {
            return true;
        }

        if (fecha == null) {
            return false;
        }

        boolean cumpleDesde = fechaDesde == null || !fecha.isBefore(fechaDesde);
        boolean cumpleHasta = fechaHasta == null || !fecha.isAfter(fechaHasta);

        return cumpleDesde && cumpleHasta;
    }
}
