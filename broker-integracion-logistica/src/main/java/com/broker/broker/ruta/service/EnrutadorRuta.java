package com.broker.broker.ruta.service;

import java.util.function.Function;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.client.ClienteLogistica;
import com.broker.broker.donacion.client.ClienteLogisticaExtra;
import com.broker.broker.donacion.client.ClienteLogisticaPropia;

@Service
public class EnrutadorRuta {
    private final ClienteLogisticaPropia clientePropia;
    private final ClienteLogisticaExtra clienteExtra;

    public EnrutadorRuta(ClienteLogisticaPropia clientePropia, ClienteLogisticaExtra clienteExtra) {
        this.clientePropia = clientePropia;
        this.clienteExtra = clienteExtra;
    }

    public ResponseEntity<String> iniciarRuta(String patente, String fecha) {
        return conRespaldo(cliente -> cliente.iniciarRuta(patente, fecha));
    }

    public ResponseEntity<String> obtenerRuta(String patente, String fecha) {
        return conRespaldo(cliente -> cliente.obtenerRuta(patente, fecha));
    }

    /** Rutas del día de la logística propia (la externa no ofrece esta consulta). */
    public ResponseEntity<String> obtenerRutasDelDia(String fecha) {
        return clientePropia.obtenerRutasDelDia(fecha);
    }

    public ResponseEntity<String> obtenerSiguienteEntrega(String patente, String fecha) {
        return conRespaldo(cliente -> cliente.obtenerSiguienteEntrega(patente, fecha));
    }

    // Si la ruta no existe en la logística propia, se busca en la extra.
    private ResponseEntity<String> conRespaldo(Function<ClienteLogistica, ResponseEntity<String>> operacion) {
        ResponseEntity<String> respuesta = operacion.apply(clientePropia);

        if (respuesta.getStatusCode() == HttpStatus.NOT_FOUND) {
            return operacion.apply(clienteExtra);
        }

        return respuesta;
    }
}
