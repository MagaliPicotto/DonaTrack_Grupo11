package com.logistica.servicio_logistica.ruta.services;

import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.repository.RutaRepository;
import com.logistica.servicio_logistica.entrega.repository.EntregaRepository;

import java.util.List;
import java.util.Objects;
import java.time.LocalDate;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class GestorRuta {
    private static final Logger log = LoggerFactory.getLogger(GestorRuta.class);

    private final RutaRepository rutaRepository;
    private final EntregaRepository entregaRepository;
    //private List<Ruta> rutas; ahora se obtiene directamente de la base de datos

    public GestorRuta(RutaRepository rutaRepository, EntregaRepository entregaRepository) {
        this.rutaRepository = rutaRepository;
        this.entregaRepository = entregaRepository;
    }

    public Ruta agregarRuta(Ruta ruta) {
        Objects.requireNonNull(ruta, "La ruta no puede ser null");
        return rutaRepository.save(ruta);
    }

    public void agregarVariasRutas(List<Ruta> nuevasRutas) {
        Objects.requireNonNull(nuevasRutas, "La lista de rutas no puede ser null");
        rutaRepository.saveAll(nuevasRutas);
    }

    public Ruta obtenerRuta(String patente, LocalDate fecha) {
         List<Ruta> rutasEncontradas = rutaRepository.findByPatenteCamionAndFecha(patente, fecha);
        return rutasEncontradas.isEmpty() ? null : rutasEncontradas.get(0);
        }
    
    /** La ruta más reciente que lleva esa entrega, o null si no salió en ninguna. */
    public Ruta rutaDeLaEntrega(String idEntrega) {
        return rutaRepository.findByIdsEntregas(idEntrega).stream()
            .max(java.util.Comparator.comparing(Ruta::getFecha, java.util.Comparator.nullsFirst(java.util.Comparator.naturalOrder())))
            .orElse(null);
    }

    /** Todas las rutas de una fecha (una por camión). */
    public List<Ruta> obtenerDelDia(LocalDate fecha) {
        return rutaRepository.findByFecha(fecha);
    }

    public List<Ruta> obtenerTodas() {
        return rutaRepository.findAll();
    }

    /**
     * Inicia la ruta y registra quién la arrancó y cuándo. Si ya la había iniciado otro chofer, no se puede
     * (IllegalStateException): el admin la reasigna con {@link #reasignar}.
     */
    public void iniciar(Ruta ruta, String idChofer) {
        if (!ruta.laPuedeSeguir(idChofer)) {
            throw new IllegalStateException("La ruta ya la inició otro chofer.");
        }
        if (ruta.getFechaInicio() == null) {
            ruta.setFechaInicio(java.time.LocalDateTime.now());
        }
        if (idChofer != null) {
            ruta.setIdChofer(idChofer);
        }
        iniciar(ruta);
        log.info("Ruta iniciada. Camión {}, fecha {}, chofer {}.", ruta.getPatenteCamion(), ruta.getFecha(), ruta.getIdChofer());
    }

    /** El chofer terminó el recorrido; ver {@link Ruta#finalizar}. */
    public void finalizar(Ruta ruta, String idChofer) {
        ruta.finalizar(idChofer);
        rutaRepository.save(ruta);
        log.info("Recorrido finalizado. Camión {}, fecha {}, chofer {}.", ruta.getPatenteCamion(), ruta.getFecha(), idChofer);
    }

    /**
     * Cierra las rutas de días anteriores que quedaron abiertas con alguna entrega en camino (el chofer no terminó el
     * recorrido): sin el cierre, el camión «no pasó» por esas paradas y no se puede informar que no se recibieron. Las
     * entregas no cambian. Las rutas sin entregas en camino (por ejemplo, las que nunca salieron) no se tocan.
     */
    public List<Ruta> cerrarRutasDeDiasAnteriores(LocalDate hoy) {
        List<Ruta> cerradas = rutaRepository.findAll().stream()
            .filter(ruta -> ruta.getFecha() != null && ruta.getFecha().isBefore(hoy) && ruta.getFechaFin() == null)
            .filter(this::tieneEntregasEnCamino)
            .toList();
        for (Ruta ruta : cerradas) {
            ruta.cerrarPorDiaVencido();
            rutaRepository.save(ruta);
            log.info("Ruta de un día anterior cerrada. Camión {}, fecha {}.", ruta.getPatenteCamion(), ruta.getFecha());
        }
        return cerradas;
    }

    private boolean tieneEntregasEnCamino(Ruta ruta) {
        return ruta.getIdsEntregas() != null && entregaRepository.findAllById(ruta.getIdsEntregas()).stream()
            .anyMatch(entrega -> entrega.getEstadoActual() == com.logistica.servicio_logistica.entrega.models.Estado.EN_TRASLADO);
    }

    /** El admin pasa la ruta a otro chofer (por ejemplo, si el que la inició no puede terminarla). */
    public Ruta reasignar(Ruta ruta, String idChofer) {
        String choferAnterior = ruta.getIdChofer();
        ruta.setIdChofer(idChofer);
        Ruta guardada = rutaRepository.save(ruta);
        log.info("Ruta reasignada. Camión {}, fecha {}, chofer anterior {}, chofer nuevo {}.",
            ruta.getPatenteCamion(), ruta.getFecha(), choferAnterior, idChofer);
        return guardada;
    }

    public void iniciar(Ruta ruta) {
    for (String idEntrega : ruta.getIdsEntregas()) {
        Objects.requireNonNull(idEntrega, "La ruta tiene un id de entrega null");
        entregaRepository.findById(idEntrega).ifPresent(entrega -> {
            entrega.iniciarTraslado(ruta.getPatenteCamion());
            entregaRepository.save(entrega);
        });
    }
}
}
