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
import com.donaciones.serviciodonacionesydonantes.asignacion.services.GestorAsignacion;

@RestController
@RequestMapping("/asignaciones")
public class AsignacionController {
    private final GestorAsignacion gestorAsignacion;

    public AsignacionController(GestorAsignacion gestorAsignacion) {
        this.gestorAsignacion = gestorAsignacion;
    }

    @GetMapping("/posibles")
    public ResponseEntity<List<AsignacionesPosibles>> getAsignacionesPosibles(@RequestParam Integer idDonante) {
        return ResponseEntity.ok(gestorAsignacion.obtenerAsignacionesPosiblesDonacion(idDonante));
    }

    @GetMapping("/realizadas")
    public ResponseEntity<List<Asignacion>> getAsignacionesRealizadas() {
        return ResponseEntity.ok(gestorAsignacion.getAsignacionesRealizadas());
    }

    @PostMapping("/asignar")
    public ResponseEntity<Void> asignarDonacion(@RequestParam int idAsigPos, @RequestParam int indexEntidad) {
        gestorAsignacion.asignarDonacion(idAsigPos, indexEntidad);
        return ResponseEntity.ok().build();
    }
}
