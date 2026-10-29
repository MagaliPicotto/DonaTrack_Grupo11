package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionRepository;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.persona.models.Documento;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;

@Service
public class GestorDonaciones {

    private final ClienteServicioIncentivos clienteServicioIncentivos;
    private final DonacionRepository donacionRepository;
    private final DonacionIndependienteRepository donacionIndependienteRepository;

    public GestorDonaciones(
        ClienteServicioIncentivos clienteServicioIncentivos,
        DonacionRepository donacionRepository,
        DonacionIndependienteRepository donacionIndependienteRepository
    ) {
        this.clienteServicioIncentivos = clienteServicioIncentivos;
        this.donacionRepository = donacionRepository;
        this.donacionIndependienteRepository = donacionIndependienteRepository;
    }

    public void agregarDonacion(Donacion donacion) {
        donacion.segmentarDonacion();
        if (donacion.getDonante() != null) {
            donacion.getDonante().setUltimaInteraccion(LocalDate.now());
            donacion.getDonante().setNotificadoPorInactividad(false);
        }
        donacionRepository.guardar(donacion);
        actualizarProgresoMisionDonante(donacion);
    }

    public void guardar(DonacionIndependiente segmento) {
        donacionIndependienteRepository.guardar(segmento);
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

    public boolean donanteTieneDonaciones(Donante donante) {
        return donante != null && donacionRepository.existePorDonante(donante.getId());
    }

    public List<DonacionIndependiente> obtenerTodasLasDonacionesIndependientes() {
        return donacionIndependienteRepository.buscarTodas();
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientes(
        Donante donante,
        LocalDate fechaDesde,
        LocalDate fechaHasta
    ) {
        if (donante == null) {
            return List.of();
        }
        return donacionIndependienteRepository.listarPorDonante(donante.getId(), fechaDesde, fechaHasta);
    }

    public DonacionIndependiente buscarDonacionIndependiente(DonacionIndependiente donacion) {
        UUID idBuscado = donacion == null ? null : donacion.getId();
        return buscarDonacionIndependiente(idBuscado);
    }

    public DonacionIndependiente buscarDonacionIndependiente(UUID id) {
        return donacionIndependienteRepository.buscarPorId(id)
            .orElseThrow(() -> new IllegalArgumentException(
                "No existe la donacion independiente con id " + id
            ));
    }

    public List<DonacionIndependiente> obtenerDonacionesIndependientesPersona(
        Documento documento,
        LocalDate fechaDesde,
        LocalDate fechaHasta
    ) {
        return donacionIndependienteRepository.listarPorDocumento(documento, fechaDesde, fechaHasta);
    }
}
