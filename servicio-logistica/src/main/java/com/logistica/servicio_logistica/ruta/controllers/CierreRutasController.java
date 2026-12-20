package com.logistica.servicio_logistica.ruta.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.ruta.dto.RutaDto;
import com.logistica.servicio_logistica.ruta.jobs.CierreRutasDiasAnteriores;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/ruta")
@Tag(name = "Rutas", description = "Consulta e inicio de las rutas de reparto generadas para cada camión.")
public class CierreRutasController {
    private final CierreRutasDiasAnteriores cierre;

    public CierreRutasController(CierreRutasDiasAnteriores cierre) {
        this.cierre = cierre;
    }

    @Operation(summary = "Cerrar las rutas de días anteriores",
            description = "Ejecuta a mano el job de las 00:30: cierra las rutas de días anteriores que quedaron abiertas con entregas en camino, para que se pueda informar que no se recibieron. Las entregas no cambian.")
    @ApiResponse(responseCode = "200", description = "Rutas cerradas en esta ejecución (vacío si no había ninguna).")
    @PostMapping("/cerrar-dias-anteriores")
    public ResponseEntity<List<RutaDto>> cerrarDiasAnteriores() {
        return ResponseEntity.ok(cierre.ejecutar().stream().map(RutaDto::new).toList());
    }
}
