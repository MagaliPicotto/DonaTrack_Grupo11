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

    // Ubicación para el mapa: la última entrega ya cerrada (ENTREGADA o NO_RECIBIDA) de la ruta del camión en esa fecha,
    // según el orden de la ruta; si no hay ninguna, el depósito.
    public UbicacionCamionDto ubicar(String patente, LocalDate fecha) {
        Ruta ruta = gestorRuta.obtenerRuta(patente, fecha);

        if (ruta != null) {
            List<String> idsEntregas = ruta.getIdsEntregas();

            for (int i = idsEntregas.size() - 1; i >= 0; i--) {
                Entrega entrega = gestorEntregas.buscarEntregaPorId(idsEntregas.get(i));

                if (entrega != null && estaCerrada(entrega) && tieneCoordenadas(entrega)) {
                    Direccion direccion = entrega.getDireccionEntrega();
                    return new UbicacionCamionDto(direccion.getLatitud(), direccion.getLongitud());
                }
            }
        }

        return new UbicacionCamionDto(latitudDeposito, longitudDeposito);
    }

    /**
     * Misma regla que {@link #ubicar}, con las entregas de la ruta ya cargadas y en el orden de la ruta (sin volver a
     * consultar la base). La usa la consulta de las rutas del día.
     */
    public UbicacionCamionDto ubicarEn(List<Entrega> entregasEnOrden) {
        for (int i = entregasEnOrden.size() - 1; i >= 0; i--) {
            Entrega entrega = entregasEnOrden.get(i);
            if (entrega != null && estaCerrada(entrega) && tieneCoordenadas(entrega)) {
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
