package com.broker.broker.donacion.client;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;

import com.broker.broker.donacion.dto.DonacionAsignada;

public interface ClienteLogistica {
    boolean estaDisponible();

    ResponseEntity<String> enviar(DonacionAsignada donacion);

    ResponseEntity<String> confirmarRecepcion(String idEntrega, String foto);

    ResponseEntity<String> marcarNoRecibida(String idEntrega);
    ResponseEntity<String> marcarPendiente(String idEntrega);

    ResponseEntity<String> cargarFotos(String idEntrega, List<String> fotos);

    ResponseEntity<String> iniciarRuta(String patente, String fecha);

    ResponseEntity<String> obtenerRuta(String patente, String fecha);

    ResponseEntity<String> obtenerSiguienteEntrega(String patente, String fecha);

    List<UUID> buscarDonacionesListasParaEntrega();
}
