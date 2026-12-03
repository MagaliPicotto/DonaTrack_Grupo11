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
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EnrutadorRuta.class);
    private final ClienteLogisticaPropia clientePropia;
    private final ClienteLogisticaExtra clienteExtra;

    public EnrutadorRuta(ClienteLogisticaPropia clientePropia, ClienteLogisticaExtra clienteExtra) {
        this.clientePropia = clientePropia;
        this.clienteExtra = clienteExtra;
    }

    public ResponseEntity<String> iniciarRuta(String patente, String fecha) {
        return conRespaldo("iniciar la ruta del camión " + patente + " (" + fecha + ")", cliente -> cliente.iniciarRuta(patente, fecha));
    }

    public ResponseEntity<String> obtenerRuta(String patente, String fecha) {
        return conRespaldo("consultar la ruta del camión " + patente + " (" + fecha + ")", cliente -> cliente.obtenerRuta(patente, fecha));
    }

    /**
     * Inicia la ruta registrando el chofer. Si la logística propia no la tiene (404), se busca en la externa, que no
     * registra choferes.
     */
    public ResponseEntity<String> iniciarRuta(String patente, String fecha, String idChofer) {
        ResponseEntity<String> respuesta = clientePropia.iniciarRuta(patente, fecha, idChofer);
        if (respuesta.getStatusCode() == HttpStatus.NOT_FOUND) {
            log.info("La logística propia respondió 404 al iniciar la ruta del camión {} ({}): se usa la logística extra.", patente, fecha);
        }
        return respuesta.getStatusCode() == HttpStatus.NOT_FOUND ? clienteExtra.iniciarRuta(patente, fecha) : respuesta;
    }

    public ResponseEntity<String> obtenerSiguienteEntrega(String patente, String fecha, String idChofer) {
        ResponseEntity<String> respuesta = clientePropia.obtenerSiguienteEntrega(patente, fecha, idChofer);
        if (respuesta.getStatusCode() == HttpStatus.NOT_FOUND) {
            log.info("La logística propia respondió 404 al pedir la siguiente parada del camión {} ({}): se usa la logística extra.", patente, fecha);
        }
        return respuesta.getStatusCode() == HttpStatus.NOT_FOUND
                ? clienteExtra.obtenerSiguienteEntrega(patente, fecha) : respuesta;
    }

    /** Fin del recorrido (solo la logística propia lo registra). */
    public ResponseEntity<String> finalizarRuta(String patente, String fecha, String idChofer) {
        return clientePropia.finalizarRuta(patente, fecha, idChofer);
    }

    /** Detalle de la ruta de un camión (solo la logística propia lo ofrece). */
    public ResponseEntity<String> obtenerDetalleRuta(String patente, String fecha) {
        return clientePropia.obtenerDetalleRuta(patente, fecha);
    }

    public ResponseEntity<String> reasignarChofer(String patente, String fecha, String idChofer) {
        return clientePropia.reasignarChofer(patente, fecha, idChofer);
    }

    /** Rutas del día de la logística propia (la externa no ofrece esta consulta). */
    public ResponseEntity<String> obtenerRutasDelDia(String fecha) {
        return clientePropia.obtenerRutasDelDia(fecha);
    }

    public ResponseEntity<String> obtenerSiguienteEntrega(String patente, String fecha) {
        return conRespaldo("pedir la siguiente parada del camión " + patente + " (" + fecha + ")", cliente -> cliente.obtenerSiguienteEntrega(patente, fecha));
    }

    // Si la ruta no existe en la logística propia, se busca en la extra.
    private ResponseEntity<String> conRespaldo(String descripcion, Function<ClienteLogistica, ResponseEntity<String>> operacion) {
        ResponseEntity<String> respuesta = operacion.apply(clientePropia);

        if (respuesta.getStatusCode() == HttpStatus.NOT_FOUND) {
            log.info("La logística propia respondió 404 al {}: se usa la logística extra.", descripcion);
            return operacion.apply(clienteExtra);
        }

        return respuesta;
    }
}
