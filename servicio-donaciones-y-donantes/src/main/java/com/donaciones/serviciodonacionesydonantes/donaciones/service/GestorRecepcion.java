package com.donaciones.serviciodonacionesydonantes.donaciones.service;

import java.util.List;
import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import com.donaciones.serviciodonacionesydonantes.donaciones.models.DonacionIndependiente;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EnTraslado;
import com.donaciones.serviciodonacionesydonantes.donaciones.models.EntregaFallida;
import com.donaciones.serviciodonacionesydonantes.excepciones.ConflictoException;
import com.donaciones.serviciodonacionesydonantes.excepciones.SolicitudInvalidaException;
import com.donaciones.serviciodonacionesydonantes.foto.FotoService;
import com.donaciones.serviciodonacionesydonantes.foto.TipoFoto;
import com.donaciones.serviciodonacionesydonantes.plugins.BrokerLogisticaClient;
import com.donaciones.serviciodonacionesydonantes.plugins.dto.EntregaDeDonacionDTO;

/**
 * Recepción de una donación por parte de la entidad. Orquesta: el front llama solo a donaciones, donaciones
 * le pide al broker la entrega y la marca en logística, y después actualiza sus propios estados (lo que
 * dispara las notificaciones). Una entrega puede llevar varias donaciones a la misma entidad: se confirman
 * todas juntas.
 */
@Service
public class GestorRecepcion {

    // Estado de la entrega en logística cuando la entidad informó que no la recibió.
    private static final String ESTADO_NO_RECIBIDA = "NO_RECIBIDA";

    private final GestorDonaciones gestorDonaciones;
    private final BrokerLogisticaClient broker;
    private final FotoService fotoService;

    public GestorRecepcion(GestorDonaciones gestorDonaciones, BrokerLogisticaClient broker, FotoService fotoService) {
        this.gestorDonaciones = gestorDonaciones;
        this.broker = broker;
        this.fotoService = fotoService;
    }

    /**
     * Confirma la recepción con su foto (obligatoria). Devuelve los ids de las donaciones entregadas.
     * 409 si la donación no está en traslado; 502 si logística falla (en ese caso la foto no queda guardada).
     */
    public List<UUID> confirmar(UUID idDonacion, MultipartFile foto) {
        if (foto == null || foto.isEmpty()) {
            throw new SolicitudInvalidaException("La foto de recepción es obligatoria.");
        }
        fotoService.validar(foto);
        EntregaDeDonacionDTO entrega = entregaEnTraslado(idDonacion);

        String nombreFoto = fotoService.guardar(TipoFoto.RECEPCION, foto);
        try {
            broker.confirmarRecepcion(entrega.idEntrega(), nombreFoto);
        } catch (RuntimeException e) {
            fotoService.borrar(TipoFoto.RECEPCION, nombreFoto);
            throw e;
        }

        gestorDonaciones.confirmarEntrega(entrega.idsDonaciones(), entrega.patenteCamion());
        entrega.idsDonaciones().forEach(id -> gestorDonaciones.registrarFotoRecepcion(id, nombreFoto));
        return entrega.idsDonaciones();
    }

    /**
     * La entidad informa que no recibió la entrega: en logística queda NO_RECIBIDA y en donaciones pasa a
     * ENTREGA_FALLIDA con la justificación, hasta que una persona administradora la revise y la devuelva al
     * depósito (devolverAlDeposito). Devuelve los ids de las donaciones afectadas.
     */
    public List<UUID> informarNoRecibida(UUID idDonacion, String justificacion) {
        if (justificacion == null || justificacion.isBlank()) {
            throw new SolicitudInvalidaException("La justificación es obligatoria.");
        }
        EntregaDeDonacionDTO entrega = entregaEnTraslado(idDonacion);
        broker.marcarNoRecibida(entrega.idEntrega());
        gestorDonaciones.marcarEntregaFallida(entrega.idsDonaciones(), justificacion.trim());
        return entrega.idsDonaciones();
    }

    /**
     * La persona administradora revisó una entrega no recibida y la devuelve al depósito: en logística vuelve a
     * pendiente (entra en la próxima generación de rutas) y las donaciones de la entrega vuelven a ASIGNADO.
     * 409 si la donación no está en ENTREGA_FALLIDA o la entrega no está NO_RECIBIDA.
     */
    public List<UUID> devolverAlDeposito(UUID idDonacion) {
        DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(idDonacion);
        if (!(donacion.estadoActual() instanceof EntregaFallida)) {
            throw new ConflictoException("La donación " + idDonacion + " no tiene una entrega fallida.");
        }
        EntregaDeDonacionDTO entrega = broker.buscarEntregaPorDonacion(idDonacion)
            .orElseThrow(() -> new ConflictoException("La donación " + idDonacion + " no tiene una entrega en logística."));
        if (!ESTADO_NO_RECIBIDA.equals(entrega.estado())) {
            throw new ConflictoException("La entrega " + entrega.idEntrega() + " no está marcada como no recibida.");
        }
        broker.marcarPendiente(entrega.idEntrega());
        return gestorDonaciones.devolverAlDeposito(entrega.idsDonaciones());
    }

    private EntregaDeDonacionDTO entregaEnTraslado(UUID idDonacion) {
        DonacionIndependiente donacion = gestorDonaciones.buscarDonacionIndependiente(idDonacion);
        if (!(donacion.estadoActual() instanceof EnTraslado)) {
            throw new ConflictoException("La donación " + idDonacion + " no está en traslado.");
        }
        return broker.buscarEntregaPorDonacion(idDonacion)
            .orElseThrow(() -> new ConflictoException("La donación " + idDonacion + " no tiene una entrega en logística."));
    }
}
