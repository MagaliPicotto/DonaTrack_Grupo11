package com.broker.broker.donacion.client;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.dto.Direccion;
import com.broker.broker.donacion.dto.DonacionAsignada;

@Service
public class ClienteLogisticaExterna implements ClienteLogistica {
    private static final Logger log = LoggerFactory.getLogger(ClienteLogisticaExterna.class);

    @Override
    public boolean estaDisponible() {
        return true;
    }

    @Override
    public ResponseEntity<String> enviar(DonacionAsignada donacion) {
        log.info("Donación derivada al servicio de logística externo. Dirección: {}", describir(donacion));
        return ResponseEntity.ok("Derivada a logística externa");
    }

    private String describir(DonacionAsignada donacion) {
        if (donacion == null || donacion.getDireccion() == null) {
            return "sin dirección";
        }

        Direccion direccion = donacion.getDireccion();
        return direccion.getCalle() + " " + direccion.getNumero() + ", "
                + direccion.getCiudad() + ", " + direccion.getProvincia();
    }
}
