package com.broker.broker.camion.service;

import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.client.ClienteLogisticaPropia;

/** Camiones: solo la logística propia maneja la flota (la extra no guarda datos). */
@Service
public class EnrutadorCamion {
    private final ClienteLogisticaPropia clientePropia;

    public EnrutadorCamion(ClienteLogisticaPropia clientePropia) {
        this.clientePropia = clientePropia;
    }

    public ResponseEntity<String> obtenerUbicacion(String patente) {
        return clientePropia.obtenerUbicacionCamion(patente);
    }

    public ResponseEntity<String> listar() {
        return clientePropia.listarCamiones();
    }

    public ResponseEntity<String> listarDisponibles() {
        return clientePropia.listarCamionesDisponibles();
    }

    public ResponseEntity<String> camionesDeChofer(String idChofer) {
        return clientePropia.camionesDeChofer(idChofer);
    }

    public ResponseEntity<String> obtener(String patente) {
        return clientePropia.obtenerCamion(patente);
    }

    public ResponseEntity<String> agregar(String camionJson) {
        return clientePropia.agregarCamion(camionJson);
    }

    public ResponseEntity<String> modificar(String patente, String camionJson) {
        return clientePropia.modificarCamion(patente, camionJson);
    }

    public ResponseEntity<String> cambiarDisponibilidad(String patente) {
        return clientePropia.cambiarDisponibilidadCamion(patente);
    }

    public ResponseEntity<String> eliminar(String patente) {
        return clientePropia.eliminarCamion(patente);
    }
}
