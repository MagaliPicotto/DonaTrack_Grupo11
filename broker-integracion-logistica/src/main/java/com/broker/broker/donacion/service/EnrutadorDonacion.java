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
        if (verificadorAmba.esAmba(donacion.getDireccion()) && clientePropia.estaDisponible()) {
            return clientePropia.enviar(donacion);
        }

        if (clienteExtra.estaDisponible()) {
            return clienteExtra.enviar(donacion);
        }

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
