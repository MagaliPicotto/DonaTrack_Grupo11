package com.logistica.servicio_logistica.controllers;

import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.service.GestorEntregas;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

import com.logistica.servicio_logistica.dto.EntregaDto;
import com.logistica.servicio_logistica.request.ActualizarEstadoEntregaRequest;
import com.logistica.servicio_logistica.request.AgregarDonacionRequest;
import com.logistica.servicio_logistica.request.AgregarDonacionesAsignadasRequest;

@RestController
@RequestMapping("/entregas")
public class EntregasController {

    private final GestorEntregas gestorEntregas;

    public EntregasController(GestorEntregas gestorEntregas) {
        this.gestorEntregas = gestorEntregas;
    }

    // No hay endpoint para crear entregas: GestorEntregas.crearEntrega() se
    // ejecuta internamente (batch de madrugada) antes de generar las rutas
    // del día, no a pedido de un cliente HTTP.

    @GetMapping
    public ResponseEntity<List<EntregaDto>> getEntregas() {
        List<EntregaDto> dtos = gestorEntregas.getEntregas().stream()
                .map(EntregaDto::new)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }

    @GetMapping("/{idEntrega}")
    public ResponseEntity<EntregaDto> getEntrega(@PathVariable Long idEntrega) {
        Entrega entrega = gestorEntregas.buscarEntregaPorId(idEntrega);
        return ResponseEntity.ok(new EntregaDto(entrega));
    }

    @PostMapping("/{idEntrega}/donaciones")
    public ResponseEntity<Void> agregarDonacion(@PathVariable Long idEntrega,
                                                @RequestBody AgregarDonacionRequest request) {
        gestorEntregas.agregarDonacion(request.getIdDonacion(), idEntrega);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{idEntrega}/estado")
    public ResponseEntity<Void> actualizarEstadoEntrega(@PathVariable Long idEntrega,
                                                          @RequestBody ActualizarEstadoEntregaRequest request) {
        gestorEntregas.actualizarEstadoEntrega(idEntrega, request.getNuevoEstado());
        return ResponseEntity.ok().build();
    }

    @PostMapping("/donaciones-asignadas")
    public ResponseEntity<Void> agregarDonacionesAsignadas(@RequestBody AgregarDonacionesAsignadasRequest request) {
        gestorEntregas.agregarDonaciones(request.getDonaciones());
        return ResponseEntity.ok().build();
    }
}
