package com.donaciones.serviciodonacionesydonantes.asignacion.services;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionPosible;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionPosibleRepository;
import com.donaciones.serviciodonacionesydonantes.asignacion.repositories.AsignacionRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnDeposito;
import com.donaciones.serviciodonacionesydonantes.donaciones.service.GestorDonaciones;
import com.donaciones.serviciodonacionesydonantes.entidad.models.EntidadBeneficiaria;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.necesidad.models.Necesidad;

@Service
public class GestorAsignacion {

    private static final Logger log = LoggerFactory.getLogger(GestorAsignacion.class);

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
        UUID idEntidad = elegida.getEntidad() == null ? null : elegida.getEntidad().getId();
        if (elegida.getEntidad() != null && elegida.getEntidad().estaDadaDeBaja()) {
            log.info("Asignación rechazada: donación {}, necesidad {}, entidad {} dada de baja",
                idDonacion, idNecesidad, idEntidad);
            throw new ConflictoException("La entidad beneficiaria de esa necesidad está dada de baja.");
        }

        Asignacion realizada = elegida.asignar();
        DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(idDonacion);
        if (donacion.getDonacion() != null && donacion.getDonacion().estaDadaDeBaja()) {
            log.info("Asignación rechazada: donación {} dada de baja (necesidad {}, entidad {})",
                idDonacion, idNecesidad, idEntidad);
            throw new ConflictoException("La donación está dada de baja, no se puede asignar.");
        }
        if (!(donacion.estadoActual() instanceof EnDeposito enDeposito)) {
            log.info("Asignación rechazada: donación {} en estado {}, no en depósito (necesidad {}, entidad {})",
                idDonacion, donacion.getTipoEstadoDonacion(), idNecesidad, idEntidad);
            throw new ConflictoException("La donación no está en depósito, no se puede asignar.");
        }
        enDeposito.asignar(donacion);
        avisador.alAsignar(realizada);
        guardarRealizada(realizada);
        gestorDonaciones.guardar(donacion);
        log.info("Asignación confirmada: donación {}, necesidad {}, entidad {}; estado EN_DEPOSITO -> ASIGNADO",
            idDonacion, idNecesidad, idEntidad);
        return realizada;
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

    /**
     * Asignación de cada donación (una sola consulta para todas). Si una donación se asignó más de una vez (por
     * ejemplo, después de una entrega fallida), queda la más reciente. Las que no tienen asignación no aparecen.
     */
    public java.util.Map<UUID, Asignacion> buscarRealizadas(java.util.Collection<UUID> idsDonaciones) {
        java.util.Map<UUID, Asignacion> porDonacion = new java.util.HashMap<>();
        for (Asignacion asignacion : this.realizadas.buscarPorDonaciones(idsDonaciones)) {
            porDonacion.merge(asignacion.getDonacion().getId(), asignacion, GestorAsignacion::masReciente);
        }
        return porDonacion;
    }

    private static Asignacion masReciente(Asignacion a, Asignacion b) {
        if (a.getFecha() == null) {
            return b;
        }
        if (b.getFecha() == null) {
            return a;
        }
        return b.getFecha().isAfter(a.getFecha()) ? b : a;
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
