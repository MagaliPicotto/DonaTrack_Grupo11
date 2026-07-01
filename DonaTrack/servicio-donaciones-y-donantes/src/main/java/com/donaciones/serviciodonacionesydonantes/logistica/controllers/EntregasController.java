package com.donaciones.serviciodonacionesydonantes.logistica.controllers;

import com.donaciones.serviciodonacionesydonantes.logistica.models.Entrega;
import com.donaciones.serviciodonacionesydonantes.logistica.service.EntregaService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

import com.donaciones.serviciodonacionesydonantes.logistica.dto.EntregaDto;
import com.donaciones.serviciodonacionesydonantes.logistica.request.AgregarDonacionRequest;
import com.donaciones.serviciodonacionesydonantes.logistica.request.CrearEntregaRequest;
import com.donaciones.serviciodonacionesydonantes.logistica.service.EntregaService;
import com.donaciones.serviciodonacionesydonantes.models.donacionModel.DonacionIndependiente;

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
