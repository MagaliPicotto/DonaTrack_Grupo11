package com.logistica.servicio_logistica.camion.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.camion.dto.CamionDto;
import com.logistica.servicio_logistica.camion.dto.CrearCamionDto;
import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.services.CamionService;

@RestController
@RequestMapping("/camiones")
public class CamionController {

    private final CamionService camionService;

    public CamionController(CamionService camionService) {
        this.camionService = camionService;
    }

    @GetMapping
    public ResponseEntity<List<CamionDto>> listar() {
        List<CamionDto> camiones = camionService.getCamiones().stream()
                .map(CamionDto::new)
                .toList();
        return ResponseEntity.ok(camiones);
    }

    @GetMapping("/disponibles")
    public ResponseEntity<List<CamionDto>> listarDisponibles() {
        List<CamionDto> camiones = camionService.buscarCamionesDisponibles().stream()
                .map(CamionDto::new)
                .toList();
        return ResponseEntity.ok(camiones);
    }

    @GetMapping("/{patente}")
    public ResponseEntity<CamionDto> buscarPorPatente(@PathVariable String patente) {
        return ResponseEntity.ok(new CamionDto(camionService.buscarCamion(patente)));
    }

    @PostMapping
    public ResponseEntity<Void> agregar(@RequestBody CrearCamionDto request) {
        Camion camion = new Camion(
                request.patente(),
                request.volumen(),
                request.altura(),
                request.carga(),
                request.disponible()
        );
        camionService.agregarCamion(camion);
        return ResponseEntity.ok().build();
    }

    @DeleteMapping("/{patente}")
    public ResponseEntity<Void> eliminar(@PathVariable String patente) {
        camionService.eliminarCamion(patente);
        return ResponseEntity.ok().build();
    }

    @PatchMapping("/{patente}/disponibilidad")
    public ResponseEntity<Void> cambiarDisponibilidad(@PathVariable String patente,
                                                      @RequestParam boolean disponible) {
        Camion camion = camionService.buscarCamion(patente);
        camion.setDisponible(disponible);
        return ResponseEntity.ok().build();
    }
}