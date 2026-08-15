package com.logistica.servicio_logistica.entrega.controllers;

import java.util.List;
import java.util.stream.Collectors;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.dto.EntregaDto;
import com.logistica.servicio_logistica.models.Entrega;
import com.logistica.servicio_logistica.request.AgregarDonacionRequest;
import com.logistica.servicio_logistica.request.CrearEntregaRequest;
import com.logistica.servicio_logistica.service.EntregaService;


@RestController
@RequestMapping("/entregas")
public class EntregasController {

    private final EntregaService entregaService;

    public EntregasController(EntregaService entregaService) {
        this.entregaService = entregaService;
    }

    @GetMapping
    public ResponseEntity<List<EntregaDto>> getEntregas() {
        List<EntregaDto> dtos = entregaService.getEntregas().stream()
                .map(EntregaDto::new)
                .collect(Collectors.toList());
        return ResponseEntity.ok(dtos);
    }   

    @PostMapping
    public ResponseEntity<EntregaDto> crearEntrega(@RequestBody CrearEntregaRequest request) {
        Entrega entrega = entregaService.crearEntrega(request);
        return ResponseEntity.ok(new EntregaDto(entrega));
    }

    @PostMapping("/{idEntrega}/donaciones")
    public ResponseEntity<Void> agregarDonacion(@PathVariable Long idEntrega,
                                                @RequestBody AgregarDonacionRequest request) {
        entregaService.agregarDonacion(request.getDonacion(), idEntrega);
        return ResponseEntity.ok().build();
    }
}
