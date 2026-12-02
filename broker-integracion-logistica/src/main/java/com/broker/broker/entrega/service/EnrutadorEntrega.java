package com.broker.broker.entrega.service;

import java.util.List;
import java.util.function.Function;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.client.ClienteLogistica;
import com.broker.broker.donacion.client.ClienteLogisticaExtra;
import com.broker.broker.donacion.client.ClienteLogisticaPropia;

@Service
public class EnrutadorEntrega {
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(EnrutadorEntrega.class);
    private final ClienteLogisticaPropia clientePropia;
    private final ClienteLogisticaExtra clienteExtra;

    public EnrutadorEntrega(ClienteLogisticaPropia clientePropia, ClienteLogisticaExtra clienteExtra) {
        this.clientePropia = clientePropia;
        this.clienteExtra = clienteExtra;
    }

    public ResponseEntity<String> confirmarRecepcion(String idEntrega, String foto) {
        return conRespaldo("confirmar recepción de la entrega " + idEntrega, cliente -> cliente.confirmarRecepcion(idEntrega, foto));
    }

    public ResponseEntity<String> marcarNoRecibida(String idEntrega) {
        return conRespaldo("marcar no recibida la entrega " + idEntrega, cliente -> cliente.marcarNoRecibida(idEntrega));
    }

    public ResponseEntity<String> marcarPendiente(String idEntrega) {
        return conRespaldo("volver a pendiente la entrega " + idEntrega, cliente -> cliente.marcarPendiente(idEntrega));
    }

    public ResponseEntity<String> cargarFotos(String idEntrega, List<String> fotos) {
        return conRespaldo("cargar fotos de la entrega " + idEntrega, cliente -> cliente.cargarFotos(idEntrega, fotos));
    }

    // Consultas: solo la logística propia. La extra no guarda datos, y su respuesta vacía taparía un 404 real.
    public ResponseEntity<String> listarEntregas(String estado) {
        return clientePropia.listarEntregas(estado);
    }

    public ResponseEntity<String> obtenerSeguimientos(String idsDonacion) {
        return clientePropia.obtenerSeguimientos(idsDonacion);
    }

    public ResponseEntity<String> obtenerSeguimientoDonacion(String idDonacion) {
        return clientePropia.obtenerSeguimientoDonacion(idDonacion);
    }

    // Si la entrega no existe en la logística propia, se busca en la extra.
    private ResponseEntity<String> conRespaldo(String descripcion, Function<ClienteLogistica, ResponseEntity<String>> operacion) {
        ResponseEntity<String> respuesta = operacion.apply(clientePropia);

        if (respuesta.getStatusCode() == HttpStatus.NOT_FOUND) {
            log.info("La logística propia respondió 404 al {}: se usa la logística extra.", descripcion);
            return operacion.apply(clienteExtra);
        }

        return respuesta;
    }
}
