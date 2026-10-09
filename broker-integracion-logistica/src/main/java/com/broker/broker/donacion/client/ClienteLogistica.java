package com.broker.broker.donacion.client;

import java.util.List;

import org.springframework.http.ResponseEntity;

import com.broker.broker.donacion.dto.DonacionAsignada;

public interface ClienteLogistica {
    boolean estaDisponible();

    ResponseEntity<String> enviar(DonacionAsignada donacion);

    ResponseEntity<String> confirmarRecepcion(int idEntrega, String foto);

    ResponseEntity<String> marcarNoRecibida(int idEntrega);

    ResponseEntity<String> iniciarRuta(String patente, String fecha);

    ResponseEntity<String> obtenerRuta(String patente, String fecha);

    ResponseEntity<String> obtenerSiguienteEntrega(String patente, String fecha);

    List<Integer> buscarDonacionesListasParaEntrega();
}
