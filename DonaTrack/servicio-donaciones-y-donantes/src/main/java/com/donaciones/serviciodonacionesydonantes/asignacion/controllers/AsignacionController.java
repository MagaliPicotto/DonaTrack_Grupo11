    package com.donaciones.serviciodonacionesydonantes.asignacion.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.AsignacionService;


@RestController
@RequestMapping("/asignaciones")
public class AsignacionController {
    private final AsignacionService asignacionService;

    public AsignacionController(AsignacionService asignacionService) {
        this.asignacionService = asignacionService;
    }

    @GetMapping("/posibles")
    public ResponseEntity<List<AsignacionesPosibles>> getAsignacionesPosibles(@RequestParam String idDonante) {
        return ResponseEntity.ok(asignacionService.obtenerAsignacionesPosiblesDonacion(idDonante));
    }

    @GetMapping("/realizadas")
    public ResponseEntity<List<Asignacion>> getAsignacionesRealizadas() {
        return ResponseEntity.ok(asignacionService.getAsignacionesRealizadas());
    }

    @PostMapping("/asignar")
    public ResponseEntity<Void> asignarDonacion(@RequestParam int idAsigPos, @RequestParam int indexEntidad) {
        asignacionService.asignarDonacion(idAsigPos, indexEntidad);
        return ResponseEntity.ok().build();
    }
}