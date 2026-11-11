package com.broker.broker.camion.service;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.client.ClienteLogisticaPropia;

@Service
public class EnrutadorCamion {
    private final ClienteLogisticaPropia clientePropia;

    public EnrutadorCamion(ClienteLogisticaPropia clientePropia) {
        this.clientePropia = clientePropia;
    }

    // Solo la logística propia: la extra no maneja la flota ni guarda datos.
    public ResponseEntity<String> obtenerUbicacion(String patente) {
        return clientePropia.obtenerUbicacionCamion(patente);
    }
}
