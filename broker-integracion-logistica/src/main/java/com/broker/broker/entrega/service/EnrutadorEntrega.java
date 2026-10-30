package com.broker.broker.entrega.service;

import java.util.function.Function;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;

import com.broker.broker.donacion.client.ClienteLogistica;
import com.broker.broker.donacion.client.ClienteLogisticaExtra;
import com.broker.broker.donacion.client.ClienteLogisticaPropia;

@Service
public class EnrutadorEntrega {
    private final ClienteLogisticaPropia clientePropia;
    private final ClienteLogisticaExtra clienteExtra;

    public EnrutadorEntrega(ClienteLogisticaPropia clientePropia, ClienteLogisticaExtra clienteExtra) {
        this.clientePropia = clientePropia;
        this.clienteExtra = clienteExtra;
    }

    public ResponseEntity<String> confirmarRecepcion(String idEntrega, String foto) {
        return conRespaldo(cliente -> cliente.confirmarRecepcion(idEntrega, foto));
    }

    public ResponseEntity<String> marcarNoRecibida(String idEntrega) {
        return conRespaldo(cliente -> cliente.marcarNoRecibida(idEntrega));
    }

    // Si la entrega no existe en la logística propia, se busca en la extra.
    private ResponseEntity<String> conRespaldo(Function<ClienteLogistica, ResponseEntity<String>> operacion) {
        ResponseEntity<String> respuesta = operacion.apply(clientePropia);

        if (respuesta.getStatusCode() == HttpStatus.NOT_FOUND) {
            return operacion.apply(clienteExtra);
        }

        return respuesta;
    }
}
