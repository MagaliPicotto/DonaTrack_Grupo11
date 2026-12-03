package com.broker.broker.donacion.client;

import java.util.List;
import java.util.UUID;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.dto.Direccion;
import com.broker.broker.donacion.dto.DonacionAsignada;

@Service
public class ClienteLogisticaExtra implements ClienteLogistica {
    private static final Logger log = LoggerFactory.getLogger(ClienteLogisticaExtra.class);

    @Override
    public boolean estaDisponible() {
        return true;
    }

    @Override
    public ResponseEntity<String> enviar(DonacionAsignada donacion) {
        log.info("Donación {} derivada al servicio de logística externo. Zona: {}",
                donacion == null ? null : donacion.getId(), describir(donacion));
        return ResponseEntity.ok("Derivada a logística externa");
    }

    @Override
    public ResponseEntity<String> confirmarRecepcion(String idEntrega, String foto) {
        log.info("Recepción de la entrega {} derivada al servicio de logística externo.", idEntrega);
        return ResponseEntity.ok("Derivada a logística externa");
    }

    @Override
    public ResponseEntity<String> marcarNoRecibida(String idEntrega) {
        log.info("No recepción de la entrega {} derivada al servicio de logística externo.", idEntrega);
        return ResponseEntity.ok("Derivada a logística externa");
    }

    @Override
    public ResponseEntity<String> marcarPendiente(String idEntrega) {
        log.info("Vuelta a pendiente de la entrega {} derivada al servicio de logística externo.", idEntrega);
        return ResponseEntity.ok("Derivada a logística externa");
    }

    @Override
    public ResponseEntity<String> cargarFotos(String idEntrega, List<String> fotos) {
        log.info("Carga de fotos de la entrega {} derivada al servicio de logística externo.", idEntrega);
        return ResponseEntity.ok("Derivada a logística externa");
    }

    @Override
    public ResponseEntity<String> iniciarRuta(String patente, String fecha) {
        log.info("Inicio de la ruta del camión {} ({}) derivado al servicio de logística externo.", patente, fecha);
        return ResponseEntity.ok("Derivada a logística externa");
    }

    @Override
    public ResponseEntity<String> obtenerRuta(String patente, String fecha) {
        log.info("Consulta de la ruta del camión {} ({}) derivada al servicio de logística externo.", patente, fecha);
        return ResponseEntity.ok().build();
    }

    @Override
    public ResponseEntity<String> obtenerSiguienteEntrega(String patente, String fecha) {
        log.info("Consulta de la siguiente entrega del camión {} ({}) derivada al servicio de logística externo.", patente, fecha);
        return ResponseEntity.ok().build();
    }

    @Override
    public List<UUID> buscarDonacionesListasParaEntrega() {
        log.info("Consulta de donaciones listas para entrega derivada al servicio de logística externo.");
        return List.of();
    }

    private String describir(DonacionAsignada donacion) {
        if (donacion == null || donacion.getDireccion() == null) {
            return "sin dirección";
        }

        // Solo ciudad y provincia: calle y número son datos personales y no van a los logs.
        Direccion direccion = donacion.getDireccion();
        return direccion.getCiudad() + ", " + direccion.getProvincia();
    }
}
