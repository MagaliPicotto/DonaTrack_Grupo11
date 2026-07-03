package com.logistica.servicio_logistica.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.models.Camion;
import com.logistica.servicio_logistica.request.CrearCamionRequest;
import com.logistica.servicio_logistica.service.GestorEntregas;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@Tag(name = "Camiones", description = "Alta, baja y consulta de los camiones disponibles para las entregas")
@RestController
@RequestMapping("/camiones")
public class CamionesController {

    private final GestorEntregas gestorEntregas;

    public CamionesController(GestorEntregas gestorEntregas) {
        this.gestorEntregas = gestorEntregas;
    }

    @Operation(
            summary = "Listar camiones disponibles",
            description = "Devuelve todos los camiones dados de alta en el servicio, con su patente y su capacidad (volumen/altura/carga)."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Listado de camiones obtenido correctamente")
    })
    @GetMapping
    public ResponseEntity<List<Camion>> getCamiones() {
        return ResponseEntity.ok(gestorEntregas.getCamionesDisponibles());
    }

    @Operation(
            summary = "Dar de alta un camión",
            description = "Registra un nuevo camión disponible para armar rutas, indicando su patente y su capacidad (volumen/altura/carga). "
                    + "Esa capacidad se usa para decidir cómo se agrupan las donaciones en entregas y, más adelante, cómo se arman las rutas."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Camión agregado correctamente")
    })
    @PostMapping
    public ResponseEntity<Void> agregarCamion(@RequestBody CrearCamionRequest request) {
        Camion camion = new Camion(
                request.getPatente(),
                request.getVolumen(),
                request.getAltura(),
                request.getCarga());
        gestorEntregas.agregarCamion(camion);
        return ResponseEntity.ok().build();
    }

    @Operation(
            summary = "Dar de baja un camión",
            description = "Elimina de los camiones disponibles al que tenga la patente indicada."
    )
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Camión eliminado (o inexistente, la operación es idempotente)")
    })
    @DeleteMapping("/{patente}")
    public ResponseEntity<Void> eliminarCamion(
            @Parameter(description = "Patente del camión a eliminar", required = true)
            @PathVariable String patente) {
        gestorEntregas.eliminarCamion(patente);
        return ResponseEntity.ok().build();
    }
}
