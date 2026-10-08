package com.logistica.servicio_logistica.donacionAsignada.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;
import com.logistica.servicio_logistica.entrega.models.Entrega;
import com.logistica.servicio_logistica.entrega.services.GestorEntregas;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/donaciones")
@Tag(name = "Donaciones asignadas", description = "Recepción de donaciones ya asignadas, pendientes de agrupar en entregas.")
public class DonacionAsignadaController {
    private final GestorDonaciones gestorDonaciones;
    private final GestorEntregas gestorEntregas;

    public DonacionAsignadaController(GestorDonaciones gestorDonaciones, GestorEntregas gestorEntregas) {
        this.gestorDonaciones = gestorDonaciones;
        this.gestorEntregas = gestorEntregas;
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

    @Operation(summary = "Consultar si una donación está enrutada",
            description = "Busca la donación asignada por id. Si no existe, o si aún no forma parte de ninguna entrega, devuelve false. Si forma parte de una entrega, devuelve si esa entrega está enrutada.")
    @ApiResponses({
        @ApiResponse(responseCode = "200", description = "Consulta realizada correctamente.")
    })
    @GetMapping("/{id}/enrutada")
    public ResponseEntity<Boolean> estaEnrutada(@Parameter(example = "1") @PathVariable Integer id) {
        DonacionAsignada donacion = gestorDonaciones.obtenerDonacion(id);
        if (donacion == null) {
            return ResponseEntity.ok(false);
        }

        Entrega entrega = gestorEntregas.buscarEntregaDonacion(donacion);
        if (entrega == null) {
            return ResponseEntity.ok(false);
        }

        return ResponseEntity.ok(entrega.isEnrutada());
    }
}