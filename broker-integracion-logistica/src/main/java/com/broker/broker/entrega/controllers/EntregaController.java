package com.broker.broker.entrega.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.entrega.dto.EntregaRecibida;
import com.broker.broker.entrega.service.EnrutadorEntrega;

@RestController
@RequestMapping("/entregas")
public class EntregaController {
    private final EnrutadorEntrega enrutadorEntrega;

    public EntregaController(EnrutadorEntrega enrutadorEntrega) {
        this.enrutadorEntrega = enrutadorEntrega;
    }

    @PostMapping("/{idEntrega}/recibida")
    public ResponseEntity<String> confirmarRecepcion(
            @PathVariable String idEntrega,
            @RequestBody EntregaRecibida entregaRecibida) {
        return enrutadorEntrega.confirmarRecepcion(idEntrega, entregaRecibida.getFoto());
    }

    @PostMapping("/{idEntrega}/no-recibida")
    public ResponseEntity<String> marcarNoRecibida(@PathVariable String idEntrega) {
        return enrutadorEntrega.marcarNoRecibida(idEntrega);
    }
}
