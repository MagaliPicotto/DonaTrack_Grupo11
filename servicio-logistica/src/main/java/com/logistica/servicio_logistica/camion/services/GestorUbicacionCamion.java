package com.logistica.servicio_logistica.camion.services;

import java.time.LocalDate;
import java.util.List;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import com.logistica.servicio_logistica.camion.dto.UbicacionCamionDto;
import com.logistica.servicio_logistica.donacionAsignada.models.Direccion;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.models.Estado;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;
import com.logistica.servicio_logistica.ruta.models.Ruta;
import com.logistica.servicio_logistica.ruta.services.GestorRuta;

@Service
public class GestorUbicacionCamion {
    private final GestorRuta gestorRuta;
    private final GestorEntregas gestorEntregas;
    private final double latitudDeposito;
    private final double longitudDeposito;

    public GestorUbicacionCamion(
            GestorRuta gestorRuta,
            GestorEntregas gestorEntregas,
            @Value("${app.logistica.deposito.latitud}") double latitudDeposito,
            @Value("${app.logistica.deposito.longitud}") double longitudDeposito) {
        this.gestorRuta = gestorRuta;
        this.gestorEntregas = gestorEntregas;
        this.latitudDeposito = latitudDeposito;
        this.longitudDeposito = longitudDeposito;
    }

    // Ubicación para el mapa: la última parada de la ruta del camión en esa fecha a la que llegó (el chofer marcó
    // «Llegué» o terminó el recorrido) o cuya entrega ya se cerró (ENTREGADA o NO_RECIBIDA); si no hay ninguna, el depósito.
    public UbicacionCamionDto ubicar(String patente, LocalDate fecha) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);

        if (ruta != null && ruta.getIdsEntregas() != null) {
            List<Entrega> enOrden = ruta.getIdsEntregas().stream().map(gestorEntregas::buscarEntregaPorId).toList();
            return ubicarEn(ruta, enOrden);
        }

        return new UbicacionCamionDto(latitudDeposito, longitudDeposito);
    }

    /** Solo por las entregas cerradas (sin ruta que diga a qué paradas llegó el camión). */
    public UbicacionCamionDto ubicarEn(List<Entrega> entregasEnOrden) {
        return ubicarEn(null, entregasEnOrden);
    }

    /**
     * Misma regla que {@link #ubicar}, con las entregas de la ruta ya cargadas y en el orden de la ruta (sin volver a
     * consultar la base). La usa la consulta de las rutas del día.
     */
    public UbicacionCamionDto ubicarEn(Ruta ruta, List<Entrega> entregasEnOrden) {
        for (int i = entregasEnOrden.size() - 1; i >= 0; i--) {
            Entrega entrega = entregasEnOrden.get(i);
            boolean llego = ruta != null && entrega != null && ruta.getFechaInicio() != null && ruta.llegoA(entrega.getId());
            if (entrega != null && (llego || estaCerrada(entrega)) && tieneCoordenadas(entrega)) {
                Direccion direccion = entrega.getDireccionEntrega();
                return new UbicacionCamionDto(direccion.getLatitud(), direccion.getLongitud());
            }
        }
        return new UbicacionCamionDto(latitudDeposito, longitudDeposito);
    }

    private boolean estaCerrada(Entrega entrega) {
        Estado estado = entrega.getEstadoActual();
        return estado == Estado.ENTREGADA || estado == Estado.NO_RECIBIDA;
    }

    private boolean tieneCoordenadas(Entrega entrega) {
        Direccion direccion = entrega.getDireccionEntrega();
        return direccion != null && direccion.getLatitud() != null && direccion.getLongitud() != null;
    }
}
