package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionPosibleRepository;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnTraslado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

@Service
public class GestorAsignacion {

    private final AsignacionPosibleRepository posibles;
    private final AsignacionRepository realizadas;
    private final GestorDonaciones gestorDonaciones;
    private final AvisadorAsignacion avisador;

    public GestorAsignacion(
            AsignacionPosibleRepository posibles,
            AsignacionRepository realizadas,
            GestorDonaciones gestorDonaciones,
            AvisadorAsignacion avisador) {
        this.posibles = posibles;
        this.realizadas = realizadas;
        this.gestorDonaciones = gestorDonaciones;
        this.avisador = avisador;
    }

    /** Elige entre las posibles la de esa necesidad, la concreta, avisa y persiste. */
    public Asignacion asignar(UUID idDonacion, UUID idNecesidad) {
        if (idDonacion == null || idNecesidad == null) {
            throw new SolicitudInvalidaException("idDonacion e idNecesidad son obligatorios");
        }

        List<AsignacionPosible> opciones = listarPosibles(idDonacion);
        if (opciones.isEmpty()) {
            throw new NoEncontradoException("No hay asignaciones posibles para la donación " + idDonacion);
        }

        AsignacionPosible elegida = opciones.stream()
            .filter(opcion -> opcion.getNecesidad().getId().equals(idNecesidad))
            .findFirst()
            .orElseThrow(() -> new SolicitudInvalidaException(
                "La necesidad " + idNecesidad + " no es una opción válida para esta donación."));

        Asignacion realizada = elegida.asignar();
        DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(idDonacion);
        if (!(donacion.estadoActual() instanceof EnDeposito enDeposito)) {
            throw new ConflictoException("La donación no está en depósito, no se puede asignar.");
        }
        enDeposito.asignar(donacion);
        avisador.alAsignar(realizada);
        guardarRealizada(realizada);
        gestorDonaciones.guardar(donacion);
        return realizada;
    }

    /** Confirma la entrega de las donaciones en traslado y avisa a donante y entidad. */
    public void confirmarEntrega(List<UUID> idsDonaciones, String patenteCamion) {
        for (UUID id : idsDonaciones) {
            DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EnTraslado enTraslado) {
                EstadoDonacion nuevoEstado = enTraslado.confirmarEntrega(donacion, patenteCamion);
                avisador.alEntregar(id, nuevoEstado.getFechaCambio(), patenteCamion);
                gestorDonaciones.guardar(donacion);
            }
        }
    }

    /** Marca como fallida la entrega de las donaciones en traslado y avisa a donante y entidad. */
    public void marcarEntregaFallida(List<UUID> idsDonaciones, String justificacion) {
        for (UUID id : idsDonaciones) {
            DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EnTraslado enTraslado) {
                // La fila de entrega fallida se inserta antes de reemplazar el estado en memoria.
                if (enTraslado.marcarEntregaFallida(donacion, justificacion) instanceof EntregaFallida entregaFallida) {
                    gestorDonaciones.guardar(donacion);
                    entregaFallida.retornarAsignado(donacion);
                }
                avisador.alFallarEntrega(id, justificacion);
                gestorDonaciones.guardar(donacion);
            }
        }
    }

    public AsignacionPosible guardarPosible(AsignacionPosible posible) {
        return this.posibles.guardar(posible);
    }

    public List<AsignacionPosible> listarPosibles(UUID idDonacion) {
        return this.posibles.listarPorDonacion(idDonacion);
    }

    public boolean hayPosibles(UUID idDonacion) {
        return this.posibles.hayPorDonacion(idDonacion);
    }

    public Asignacion guardarRealizada(Asignacion asignacion) {
        return this.realizadas.guardar(asignacion);
    }

    public List<Asignacion> listarRealizadas() {
        return this.realizadas.listar();
    }

    public Optional<Asignacion> buscarRealizada(UUID idDonacion) {
        return this.realizadas.buscarPorDonacion(idDonacion);
    }

    /** Suma lo asignado a esta necesidad. desde/hasta (inclusivos) pueden ser null para no acotar. */
    public float cantidadAsignada(Necesidad necesidad, LocalDate desde, LocalDate hasta) {
        if (necesidad == null || necesidad.getId() == null) {
            return 0f;
        }
        return (float) this.realizadas.listarPorNecesidad(necesidad.getId()).stream()
                .filter(asignacion -> {
                    LocalDate fecha = asignacion.getFecha().toLocalDate();
                    return (desde == null || !fecha.isBefore(desde)) && (hasta == null || !fecha.isAfter(hasta));
                })
                .mapToDouble(asignacion -> asignacion.getDonacion().cantidadTotal())
                .sum();
    }

    public int obtenerCantAsignaciones(EntidadBeneficiaria entidad, Integer mesesAtras) {
        if (entidad == null || entidad.getId() == null) {
            return 0;
        }
        final LocalDateTime fechaLimite = mesesAtras != null
                ? LocalDateTime.now().minusMonths(mesesAtras) : null;

        return this.realizadas.contarPorEntidadDesde(entidad.getId(), fechaLimite);
    }
}
