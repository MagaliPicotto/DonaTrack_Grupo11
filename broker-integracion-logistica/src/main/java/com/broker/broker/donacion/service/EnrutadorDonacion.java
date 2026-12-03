package com.broker.broker.donacion.service;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.client.ClienteLogisticaExtra;
import com.broker.broker.donacion.client.ClienteLogisticaPropia;
import com.broker.broker.donacion.dto.DonacionAsignada;

@Service
public class EnrutadorDonacion {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EnrutadorDonacion.class);
    private final VerificadorAmba verificadorAmba;
    private final ClienteLogisticaPropia clientePropia;
    private final ClienteLogisticaExtra clienteExtra;

    public EnrutadorDonacion(
            VerificadorAmba verificadorAmba,
            ClienteLogisticaPropia clientePropia,
            ClienteLogisticaExtra clienteExtra) {
        this.verificadorAmba = verificadorAmba;
        this.clientePropia = clientePropia;
        this.clienteExtra = clienteExtra;
    }

    public ResponseEntity<String> enviarDonacion(DonacionAsignada donacion) {
        boolean esAmba = verificadorAmba.esAmba(donacion.getDireccion());
        if (esAmba && clientePropia.estaDisponible()) {
            return clientePropia.enviar(donacion);
        }

        if (clienteExtra.estaDisponible()) {
            log.info("Donación {} va a la logística extra. Motivo: {}.", donacion.getId(),
                    esAmba ? "logística propia no disponible" : "fuera del AMBA");
            return clienteExtra.enviar(donacion);
        }

        log.error("Donación {} sin logística disponible: se responde 503.", donacion.getId());
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("No hay un servicio de logística disponible");
    }

    // Junta las donaciones listas de ambas logísticas.
    public List<UUID> buscarDonacionesListasParaEntrega() {
        List<UUID> listas = new ArrayList<>(clientePropia.buscarDonacionesListasParaEntrega());
        listas.addAll(clienteExtra.buscarDonacionesListasParaEntrega());
        return listas;
    }
}
