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

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/entrega")
@Tag(name = "Entregas", description = "Confirmación y seguimiento del estado de las entregas.")
public class EntregasController {
    private final GestorEntregas gestorEntregas;

    public EntregasController(GestorEntregas gestorEntregas) {
        this.gestorEntregas = gestorEntregas;
    }

    @Operation(summary = "Confirmar recepción de una entrega", description = "Marca la entrega como ENTREGADA y guarda la foto de confirmación.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Foto de entrega subida exitosamente."),
        @ApiResponse(responseCode = "400", description = "La foto de confirmación es obligatoria."),
        @ApiResponse(responseCode = "404", description = "Entrega no encontrada.")
    })
    @PostMapping("{idEntrega}/recibida")
    public ResponseEntity<String> confirmarEntrega(
            @Parameter(description = "Id de la entrega.") @PathVariable String idEntrega,
            @RequestBody EntregaRecibidaDto entregaRecibidaDto) {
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

       this.gestorEntregas.guardarEntrega(entrega);

        return ResponseEntity.ok("Foto de entrega subida exitosamente.");
    }

    @Operation(summary = "Marcar una entrega como no recibida",
            description = "Registra que la entrega no fue recibida y la vuelve a PENDIENTE para incluirla en la próxima generación de rutas.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Entrega marcada como no recibida y vuelta a pendiente."),
        @ApiResponse(responseCode = "404", description = "Entrega no encontrada.")
    })
    @PostMapping("{idEntrega}/no-recibida")
    public ResponseEntity<String> noConfirmarEntrega(
            @Parameter(description = "Id de la entrega.") @PathVariable String idEntrega) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        entrega.marcarComoNoRecibida();
        entrega.marcarComoPendiente();
        this.gestorEntregas.guardarEntrega(entrega);
        return ResponseEntity.ok("Entrega marcada como no recibida y vuelta a pendiente.");
    }

    @Operation(summary = "Volver a marcar una entrega como pendiente")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Entrega marcada como pendiente."),
        @ApiResponse(responseCode = "404", description = "Entrega no encontrada.")
    })
    @PostMapping("{idEntrega}/pendiente")
    public ResponseEntity<String> marcarEntregaComoPendiente(
            @Parameter(description = "Id de la entrega.") @PathVariable String idEntrega) {
        Entrega entrega = this.gestorEntregas.buscarEntregaPorId(idEntrega);

        if (entrega == null) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body("Entrega no encontrada.");
        }

        entrega.marcarComoPendiente();
        this.gestorEntregas.guardarEntrega(entrega);
        return ResponseEntity.ok("Entrega marcada como pendiente.");
    }
}
