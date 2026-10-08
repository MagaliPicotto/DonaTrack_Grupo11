package com.logistica.servicio_logistica.disponibilidad.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.disponibilidad.services.DisponibilidadService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/disponible")
@Tag(name = "Disponibilidad", description = "Indica si el servicio de logística puede recibir donaciones asignadas.")
public class DisponibilidadController {
    private final DisponibilidadService disponibilidadService;

    public DisponibilidadController(DisponibilidadService disponibilidadService) {
        this.disponibilidadService = disponibilidadService;
    }

    @Operation(summary = "Consultar disponibilidad del servicio",
            description = "Por ahora siempre indica que el servicio está disponible.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Consulta realizada correctamente.")
    })
    @GetMapping
    public ResponseEntity<Boolean> estaDisponible() {
        return ResponseEntity.ok(disponibilidadService.estaDisponible());
    }
}
