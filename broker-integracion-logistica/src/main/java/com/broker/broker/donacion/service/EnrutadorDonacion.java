package com.broker.broker.donacion.service;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.client.ClienteLogisticaExterna;
import com.broker.broker.donacion.client.ClienteLogisticaPropia;
import com.broker.broker.donacion.dto.DonacionAsignada;

@Service
public class EnrutadorDonacion {
    private final VerificadorAmba verificadorAmba;
    private final ClienteLogisticaPropia clientePropia;
    private final ClienteLogisticaExterna clienteExterna;

    public EnrutadorDonacion(
            VerificadorAmba verificadorAmba,
            ClienteLogisticaPropia clientePropia,
            ClienteLogisticaExterna clienteExterna) {
        this.verificadorAmba = verificadorAmba;
        this.clientePropia = clientePropia;
        this.clienteExterna = clienteExterna;
    }

    public ResponseEntity<String> enviarDonacion(DonacionAsignada donacion) {
        if (verificadorAmba.esAmba(donacion.getDireccion()) && clientePropia.estaDisponible()) {
            return clientePropia.enviar(donacion);
        }

        if (clienteExterna.estaDisponible()) {
            return clienteExterna.enviar(donacion);
        }

        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE)
                .body("No hay un servicio de logística disponible");
    }

    public List<Integer> buscarDonacionesListasParaEntrega() {
        return clientePropia.buscarDonacionesListasParaEntrega();
    }
}
