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
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Asignado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnTraslado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.ListoParaEntregar;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.Entregado;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.TipoEstadoDonacion;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.FiltroDonaciones;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionIndependienteRepository;
import com.donaciones.serviciodonacionesydonantes.donaciones.repositories.DonacionRepository;
import com.donaciones.serviciodonacionesydonantes.donante.models.Donante;
import com.donaciones.serviciodonacionesydonantes.excepciones.NoEncontradoException;
import com.donaciones.serviciodonacionesydonantes.plugins.notificaciones.NotificacionClient;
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
            // La fecha de la donación (hoy, o una pasada si la cargó el seed) sin retroceder la última interacción.
            LocalDate fecha = donacion.getFecha() == null ? LocalDate.now() : donacion.getFecha();
            LocalDate anterior = donacion.getDonante().getUltimaInteraccion();
            donacion.getDonante().setUltimaInteraccion(anterior != null && anterior.isAfter(fecha) ? anterior : fecha);
            donacion.getDonante().setNotificadoPorInactividad(false);
        }
        donacionRepository.guardar(donacion);
        log.info("Donación registrada: id={}, donante={}, segmentadas={}", donacion.getId(),
            donacion.getDonante() == null ? null : donacion.getDonante().getId(),
            donacion.getSegmentaciones() == null ? 0 : donacion.getSegmentaciones().size());
        actualizarProgresoMisionDonante(donacion);
    }

    public void guardar(DonacionIndependiente segmento) {
        donacionIndependienteRepository.guardar(segmento);
        log.debug("Donación {} guardada en estado {}", segmento.getId(), segmento.getTipoEstadoDonacion());
    }

    /**
     * El chofer inició la ruta: sus donaciones pasan a EN_TRASLADO. Si la ruta se generó a mano en el día, el job de
     * medianoche todavía no las marcó listas para entregar: pasan antes por ese estado. Las que están en otro estado
     * (ya en traslado, entregadas) no cambian.
     */
    /** Pasa a EN_TRASLADO las donaciones de la ruta. Devuelve las que cambiaron (las que se avisan). */
    public List<UUID> iniciarTraslado(List<UUID> idsDonaciones) {
        List<UUID> enTraslado = new java.util.ArrayList<>();
        for (UUID id : idsDonaciones) {
            DonacionIndependiente donacion = buscarDonacionIndependiente(id);
            if (donacion.estadoActual() instanceof Asignado asignado) {
                asignado.planificarRuta(donacion);
            }
            if (donacion.estadoActual() instanceof ListoParaEntregar listo) {
                listo.iniciarTraslado(donacion);
                guardar(donacion);
                enTraslado.add(id);
                log.info("Cambio de estado de donación {}: -> {}", id, TipoEstadoDonacion.EN_TRASLADO);
            }
        }
        return enTraslado;
    }

    /** Confirma la entrega de las donaciones en traslado y avisa al donante y a la entidad. */
    public void confirmarEntrega(List<UUID> idsDonaciones, String patenteCamion) {
        for (UUID id : idsDonaciones) {
            DonacionIndependiente donacion = buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EnTraslado enTraslado) {
                EstadoDonacion nuevoEstado = enTraslado.confirmarEntrega(donacion, patenteCamion);
                guardar(donacion);
                log.info("Cambio de estado de donación {}: {} -> {}", id, TipoEstadoDonacion.EN_TRASLADO,
                    TipoEstadoDonacion.ENTREGADO);

                String comprobante = comprobante(nuevoEstado.getFechaCambio(), patenteCamion);
                donacion.getDonacion().getDonante().notificar(
                    notificaciones,
                    "Tu donación " + id + " fue entregada con éxito. " + comprobante
                );
                avisadorAsignacion.alEntregar(id, comprobante);
            }
        }
    }

    /**
     * La persona administradora revisó la entrega fallida y la devuelve al depósito: las donaciones vuelven a
     * ASIGNADO (siguen destinadas a la misma entidad) para entrar en una nueva ruta. Las que no estén en
     * ENTREGA_FALLIDA no cambian. Devuelve los ids que cambiaron.
     */
    public List<UUID> devolverAlDeposito(List<UUID> idsDonaciones) {
        List<UUID> devueltas = new java.util.ArrayList<>();
        for (UUID id : idsDonaciones) {
            DonacionIndependiente donacion = buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EntregaFallida entregaFallida) {
                entregaFallida.retornarAsignado(donacion);
                guardar(donacion);
                devueltas.add(id);
                log.info("Cambio de estado de donación {}: {} -> {} (devuelta al depósito)", id,
                    TipoEstadoDonacion.ENTREGA_FALLIDA, TipoEstadoDonacion.ASIGNADO);
            }
        }
        return devueltas;
    }

    /**
     * Marca como fallida la entrega de las donaciones en traslado y avisa al donante y a la entidad.
     * Quedan en ENTREGA_FALLIDA hasta que una persona administradora revise el caso y las devuelva al
     * depósito (devolverAlDeposito).
     */
    public void marcarEntregaFallida(List<UUID> idsDonaciones, String justificacion) {
        for (UUID id : idsDonaciones) {
            DonacionIndependiente donacion = buscarDonacionIndependiente(id);

            if (donacion.estadoActual() instanceof EnTraslado enTraslado) {
                enTraslado.marcarEntregaFallida(donacion, justificacion);
                guardar(donacion);
                log.info("Cambio de estado de donación {}: {} -> {}, motivo: {}", id, TipoEstadoDonacion.EN_TRASLADO,
                    TipoEstadoDonacion.ENTREGA_FALLIDA, justificacion);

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

    /** Donación original (la que registró el admin). 404 si no existe. */
    public Donacion buscarDonacion(UUID idDonacion) {
        return donacionRepository.buscarPorId(idDonacion)
            .orElseThrow(() -> new NoEncontradoException("No existe la donación con id " + idDonacion));
    }

    /**
     * Baja lógica de una donación: sus donaciones independientes dejan de listarse y de asignarse.
     * Solo si todas siguen en depósito. 404 si no existe; 409 si ya estaba dada de baja o alguna salió del depósito.
     */
    public void darDeBajaDonacion(UUID idDonacion) {
        Donacion donacion = buscarDonacion(idDonacion);
        if (donacion.estaDadaDeBaja()) {
            throw new ConflictoException("La donación " + idDonacion + " ya está dada de baja.");
        }
        boolean todasEnDeposito = donacion.getSegmentaciones().stream()
            .allMatch(segmento -> segmento.getTipoEstadoDonacion() == TipoEstadoDonacion.EN_DEPOSITO);
        if (!todasEnDeposito) {
            throw new ConflictoException(
                "La donación " + idDonacion + " no se puede dar de baja: alguna de sus partes ya salió del depósito.");
        }
        donacionRepository.darDeBaja(idDonacion, LocalDate.now());
        log.info("Donación dada de baja: id={}", idDonacion);
    }

    /** Cambia la descripción general. 404 si no existe; 409 si está dada de baja. */
    public void modificarDescripcion(UUID idDonacion, String descripcion) {
        Donacion donacion = buscarDonacion(idDonacion);
        if (donacion.estaDadaDeBaja()) {
            throw new ConflictoException("La donación " + idDonacion + " está dada de baja.");
        }
        donacionRepository.actualizarDescripcion(idDonacion, descripcion);
    }

    public List<DonacionIndependiente> listarDonacionesIndependientes(FiltroDonaciones filtro) {
        return donacionIndependienteRepository.listar(filtro);
    }

    public List<DonacionIndependiente> buscarDonacionesIndependientes(FiltroDonaciones filtro, int pagina, int tamanio) {
        return donacionIndependienteRepository.buscar(filtro, pagina, tamanio);
    }

    public long contarDonacionesIndependientes(FiltroDonaciones filtro) {
        return donacionIndependienteRepository.contar(filtro);
    }

    /** Donaciones recibidas y última entrega de cada entidad (una consulta para todas). */
    public java.util.Map<UUID, com.donaciones.serviciodonacionesydonantes.donaciones.repositories.EntregasDeEntidad> entregasPorEntidad(
            java.util.Collection<UUID> idsEntidades) {
        return donacionIndependienteRepository.entregasPorEntidad(idsEntidades);
    }

    /** Entregadas en cada mes de [desde, hasta], con los meses sin entregas en 0 (para el gráfico del panel). */
    public java.util.LinkedHashMap<java.time.YearMonth, Long> entregadasPorMes(java.time.YearMonth desde, java.time.YearMonth hasta) {
        if (desde == null || hasta == null || desde.isAfter(hasta)) {
            throw new com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException(
                "desde y hasta son obligatorios y desde no puede ser posterior a hasta");
        }
        if (desde.plusMonths(24).isBefore(hasta)) {
            throw new com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException(
                "El rango no puede superar los 24 meses");
        }
        java.util.Map<java.time.YearMonth, Long> conEntregas = donacionIndependienteRepository.contarEntregadasPorMes(desde, hasta);
        java.util.LinkedHashMap<java.time.YearMonth, Long> resultado = new java.util.LinkedHashMap<>();
        for (java.time.YearMonth mes = desde; !mes.isAfter(hasta); mes = mes.plusMonths(1)) {
            resultado.put(mes, conEntregas.getOrDefault(mes, 0L));
        }
        return resultado;
    }

    /**
     * Guarda el nombre de la foto de recepción de una donación ya entregada.
     * 404 si la donación no existe; 409 si todavía no está entregada.
     */
    public void registrarFotoRecepcion(UUID idDonacion, String nombreFoto) {
        DonacionIndependiente donacion = buscarDonacionIndependiente(idDonacion);
        if (!(donacion.estadoActual() instanceof Entregado entregado)) {
            throw new ConflictoException("La donación " + idDonacion + " todavía no fue entregada.");
        }
        entregado.setRutaFotoEntrega(nombreFoto);
        donacionIndependienteRepository.actualizarEstado(entregado);
        log.info("Foto de recepción registrada para la donación {}", idDonacion);
    }

    /** Historial de estados de la donación. 404 si la donación no existe. */
    public List<EstadoDonacion> historialDeEstados(UUID idDonacion) {
        buscarDonacionIndependiente(idDonacion);
        return donacionIndependienteRepository.historial(idDonacion);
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

    /** Historial de varias donaciones (una sola consulta), por id de donación independiente. */
    public java.util.Map<UUID, List<EstadoDonacion>> historialesDeEstados(java.util.Collection<UUID> idsDonaciones) {
        return donacionIndependienteRepository.historiales(idsDonaciones);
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
