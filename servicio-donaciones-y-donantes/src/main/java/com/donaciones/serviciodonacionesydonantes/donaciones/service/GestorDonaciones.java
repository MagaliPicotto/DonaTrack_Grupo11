package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.services.AvisadorAsignacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Donacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnTraslado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionRepository;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.plugins.NotificacionClient;
import com.donaciones.serviciodonacionesydonantes.plugins.incentivos.ClienteServicioIncentivos;

@Service
public class GestorDonaciones {

    private static final Logger log = LoggerFactory.getLogger(GestorDonaciones.class);

    private final ClienteServicioIncentivos clienteServicioIncentivos;
    private final DonacionRepository donacionRepository;
    private final DonacionIndependienteRepository donacionIndependienteRepository;
    private final NotificacionClient notificaciones;
    private final AvisadorAsignacion avisadorAsignacion;

    public GestorDonaciones(
        ClienteServicioIncentivos clienteServicioIncentivos,
        DonacionRepository donacionRepository,
        DonacionIndependienteRepository donacionIndependienteRepository,
        NotificacionClient notificaciones,
        AvisadorAsignacion avisadorAsignacion
    ) {
        this.clienteServicioIncentivos = clienteServicioIncentivos;
        this.donacionRepository = donacionRepository;
        this.donacionIndependienteRepository = donacionIndependienteRepository;
        this.notificaciones = notificaciones;
        this.avisadorAsignacion = avisadorAsignacion;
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

    /** Confirma la entrega de las donaciones en traslado y avisa al donante y a la entidad. */
    public void confirmarEntrega(List<UUID> idsDonaciones, String patenteCamion) {
        for (UUID id : idsDonaciones) {
            DonacionIndependiente donacion = buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EnTraslado enTraslado) {
                EstadoDonacion nuevoEstado = enTraslado.confirmarEntrega(donacion, patenteCamion);
                guardar(donacion);

                String comprobante = comprobante(nuevoEstado.getFechaCambio(), patenteCamion);
                donacion.getDonacion().getDonante().notificar(
                    notificaciones,
                    "Tu donación " + id + " fue entregada con éxito. " + comprobante
                );
                avisadorAsignacion.alEntregar(id, comprobante);
            }
        }
    }

    /** Marca como fallida la entrega de las donaciones en traslado y avisa al donante y a la entidad. */
    public void marcarEntregaFallida(List<UUID> idsDonaciones, String justificacion) {
        for (UUID id : idsDonaciones) {
            DonacionIndependiente donacion = buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EnTraslado enTraslado) {
                // La fila de entrega fallida se inserta antes de reemplazar el estado en memoria.
                if (enTraslado.marcarEntregaFallida(donacion, justificacion) instanceof EntregaFallida entregaFallida) {
                    guardar(donacion);
                    entregaFallida.retornarAsignado(donacion);
                }
                guardar(donacion);

                donacion.getDonacion().getDonante().notificar(
                    notificaciones,
                    "No se pudo concretar la entrega de tu donación " + id + ". Motivo: " + justificacion
                );
                avisadorAsignacion.alFallarEntrega(id, justificacion);
            }
        }
    }

    private static String comprobante(LocalDateTime fechaHora, String patenteCamion) {
        return "Fecha: " + fechaHora.toLocalDate() + ", hora: " + fechaHora.toLocalTime() + ", camión: " + patenteCamion + ".";
    }

    private void actualizarProgresoMisionDonante(Donacion donacion) {
        if (donacion.getDonante() == null || donacion.getDonante().getId() == null) {
            return;
        }

        // La donación ya quedó guardada: si incentivos falla no se corta (el cron diario recalcula el progreso).
        try {
            clienteServicioIncentivos.actualizarProgresoMision(donacion.getDonante().getId());
        } catch (RuntimeException e) {
            log.warn("No se pudo actualizar el progreso de misión del donante {}: {}", donacion.getDonante().getId(), e.getMessage());
        }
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
        return obtenerDonacionesIndependientes(donante, fechaDesde, fechaHasta, null, null, null);
    }

    /** Donaciones del donante filtradas. Cada filtro en null no acota. */
    public List<DonacionIndependiente> obtenerDonacionesIndependientes(
        Donante donante,
        LocalDate fechaDesde,
        LocalDate fechaHasta,
        TipoEstadoDonacion estado,
        String categoria,
        String subcategoria
    ) {
        if (donante == null) {
            return List.of();
        }
        return donacionIndependienteRepository.listarPorDonante(
            donante.getId(), fechaDesde, fechaHasta, estado, categoria, subcategoria);
    }

    public DonacionIndependiente buscarDonacionIndependiente(DonacionIndependiente donacion) {
        UUID idBuscado = donacion == null ? null : donacion.getId();
        return buscarDonacionIndependiente(idBuscado);
    }

    public DonacionIndependiente buscarDonacionIndependiente(UUID id) {
        return donacionIndependienteRepository.buscarPorId(id)
            .orElseThrow(() -> new NoEncontradoException(
                "No existe la donacion independiente con id " + id
            ));
    }

    public Optional<DonacionIndependiente> buscarDonacionIndependienteSiExiste(UUID id) {
        return donacionIndependienteRepository.buscarPorId(id);
    }
}
