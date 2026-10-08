package com.broker.broker.donacion.client;

import org.springframework.http.ResponseEntity;

import com.broker.broker.donacion.dto.DonacionAsignada;

public interface ClienteLogistica {
    boolean estaDisponible();

    ResponseEntity<String> enviar(DonacionAsignada donacion);
}
