package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.dominio.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.donante.services.DonanteService;
import com.donaciones.serviciodonacionesydonantes.persona.models.Persona;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaHumana;
import com.donaciones.serviciodonacionesydonantes.persona.models.PersonaJuridica;
import com.donaciones.serviciodonacionesydonantes.persona.models.TipoDocumento;

@Service
public class GestorDonacionesService {

    private final DonanteService donanteService;
    private final List<DonacionIndependiente> donacionesIndependientes;

    public GestorDonacionesService(DonanteService donanteService) {
        this.donanteService = donanteService;
        this.donacionesIndependientes = new ArrayList<>();
    }

    public Donacion registrarDonacion(Integer idDonante, Donacion donacion) {
        Donante donante = donanteService.buscarPorId(idDonante);

        donacion.setDonante(donante);
        donacion.segmentar();
        donante.agregarDonacion(donacion);

        for (DonacionIndependiente donacionIndependiente : donacion.getSegmentaciones()) {
            donacionIndependiente.setId(donacionesIndependientes.size() + 1);
            donacionesIndependientes.add(donacionIndependiente);
        }

        return donacion;
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientes(Integer idDonante, LocalDate fechaDesde, LocalDate fechaHasta) {
        return donacionesIndependientes.stream()
            .filter(donacionIndependiente -> perteneceAlDonante(donacionIndependiente, idDonante))
            .filter(donacionIndependiente -> fechaDentroDeRango(
                donacionIndependiente.getFechaAsignacion(),
                fechaDesde,
                fechaHasta
            ))
            .toList();
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientesPorDia(LocalDate fechaDesde, LocalDate fechaHasta) {
        return donacionesIndependientes.stream()
            .filter(donacionIndependiente -> fechaDentroDeRango(
                donacionIndependiente.getFechaAsignacion(),
                fechaDesde,
                fechaHasta
            ))
            .toList();
    }


    public List<DonacionIndependiente> obtenerDonacionesIndependientesPersona(
        TipoDocumento tipoDocumento,
        String documento,
        LocalDate fechaDesde,
        LocalDate fechaHasta
    ) {
        return donacionesIndependientes.stream()
            .filter(donacionIndependiente -> perteneceALaPersona(donacionIndependiente, tipoDocumento, documento))
            .filter(donacionIndependiente -> fechaDentroDeRango(
                donacionIndependiente.getFechaAsignacion(),
                fechaDesde,
                fechaHasta
            ))
            .toList();
    }

    public DonacionIndependiente buscarDonacionIndependiente(Integer idDonacion) {
        return donacionesIndependientes.stream()
            .filter(donacionIndependiente -> Objects.equals(donacionIndependiente.getId(), idDonacion))
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("No existe la donacion independiente con id " + idDonacion));
    }

    public List<DonacionIndependiente> getDonacionesIndependientes() {
        return donacionesIndependientes;
    }

    private boolean perteneceAlDonante(DonacionIndependiente donacionIndependiente, Integer idDonante) {
        return Objects.equals(donacionIndependiente.getDonacion().getDonante().getId(), idDonante);
    }

    private boolean perteneceALaPersona(
        DonacionIndependiente donacionIndependiente,
        TipoDocumento tipoDocumento,
        String documento
    ) {
        Persona persona = obtenerPersonaReferencia(donacionIndependiente);
        if (persona == null || persona.getDocumento() == null) {
            return false;
        }

        return persona.getDocumento().getTipo() == tipoDocumento
            && persona.getDocumento().getDetalle().equalsIgnoreCase(documento);
    }

    private Persona obtenerPersonaReferencia(DonacionIndependiente donacionIndependiente) {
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
