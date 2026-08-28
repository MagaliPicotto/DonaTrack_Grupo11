package com.logistica.servicio_logistica.donacionAsignada.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/donacion")
@Tag(name = "Donaciones asignadas", description = "Recepción de donaciones ya asignadas, pendientes de agrupar en entregas.")
public class DonacionAsignadaController {
    private final GestorDonaciones gestorDonaciones;

    public DonacionAsignadaController(GestorDonaciones gestorDonaciones) {
        this.gestorDonaciones = gestorDonaciones;
    }

    @Operation(summary = "Registrar una donación asignada",
            description = "Encola una donación para ser agrupada por dirección y despachada en la próxima carga de entregas (job diario). Geocodifica la dirección al registrarla.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Donación registrada correctamente."),
        @ApiResponse(responseCode = "422", description = "No se pudieron obtener las coordenadas para la dirección informada.")
    })
    @PostMapping
    public ResponseEntity<String> agregarDonacion(@RequestBody DonacionAsignada donacion) {
        try {
            gestorDonaciones.agregarDonacion(donacion);
        } catch (IllegalStateException e) {
            return ResponseEntity.unprocessableEntity().body(e.getMessage());
        }

        return ResponseEntity.ok().build();
    }
}