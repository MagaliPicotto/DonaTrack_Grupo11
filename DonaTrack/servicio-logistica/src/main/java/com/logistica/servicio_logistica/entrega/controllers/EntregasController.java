package com.logistica.servicio_logistica.entrega.controllers;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.entrega.dto.EntregaRecibidaDto;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;


@RestController
@RequestMapping("/entrega")
public class EntregasController {
    private final GestorEntregas gestorEntregas;

    public EntregasController(GestorEntregas gestorEntregas) {
        this.gestorEntregas = gestorEntregas;
    }

    @PostMapping("{idEntrega}/recibida")
    public ResponseEntity<String> confirmarEntrega(@PathVariable int idEntrega, @RequestBody EntregaRecibidaDto entregaRecibidaDto) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        String foto = entregaRecibidaDto.getFoto();

        if (foto == null || foto.isEmpty()) {
            return ResponseEntity.status(HttpStatus.BAD_REQUEST).body("La foto de confirmación es obligatoria.");
        }
        
        entrega.confirmarRecepcion();
        entrega.cargarFoto(foto);
        return ResponseEntity.ok("Foto de entrega subida exitosamente.");
    }

    @PostMapping("{idEntrega}/no-recibida")
    public ResponseEntity<String> noConfirmarEntrega(@PathVariable int idEntrega) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        entrega.marcarComoNoRecibida();
        return ResponseEntity.ok("Entrega marcada como no recibida.");
    }

    @PostMapping("{idEntrega}/pendiente")
    public ResponseEntity<String> marcarEntregaComoPendiente(@PathVariable int idEntrega) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        entrega.marcarComoPendiente();
        return ResponseEntity.ok("Entrega marcada como pendiente.");
    }
}
