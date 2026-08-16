package com.logistica.servicio_logistica.entrega.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;

import jakarta.websocket.server.PathParam;


@RestController
@RequestMapping("/etrega")
public class EntregasController {
    @PostMapping("{idEntrega}/recibida")
    public ResponseEntity<String> confirmarEntrega(@PathParam("idEntrega") int idEntrega, @RequestParam("foto") String foto) {
        GestorEntregas gestor = new GestorEntregas();
        Entrega entrega = gestor.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        entrega.confirmarRecepcion();
        entrega.cargarFoto(foto);
        return ResponseEntity.ok("Foto de entrega subida exitosamente.");
    }

    @PostMapping("{idEntrega}/no-recibida")
    public ResponseEntity<String> noConfirmarEntrega(@PathParam("idEntrega") int idEntrega) {
        GestorEntregas gestor = new GestorEntregas();
        Entrega entrega = gestor.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        entrega.marcarComoNoRecibida();
        return ResponseEntity.ok("Entrega marcada como no recibida.");
    }
}
