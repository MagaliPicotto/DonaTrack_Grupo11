package com.donaciones.serviciodonacionesydonantes.asignacion.controllers;

import java.util.List;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.donaciones.serviciodonacionesydonantes.asignacion.dto.AsignarDTO;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.Asignacion;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.AsignacionesPosibles;
import com.donaciones.serviciodonacionesydonantes.asignacion.models.OpcionEntidad;
import com.donaciones.serviciodonacionesydonantes.asignacion.services.AsignacionService;

@RestController
@RequestMapping("/asignaciones")
public class AsignacionController {
    private final AsignacionService asignacionService;

    public AsignacionController(AsignacionService asignacionService) {
        this.asignacionService = asignacionService;
    }

    @GetMapping("/posibles/{idDonacion}")
    public ResponseEntity<List<OpcionEntidad>> getAsignacionesPosibles(@PathVariable int idDonacion) {
        AsignacionesPosibles asignacionesPosibles = asignacionService.obtenerAsignacionesPosiblesDonacion(idDonacion);

        if (asignacionesPosibles == null) {
            return ResponseEntity.notFound().build();
        }

        List<OpcionEntidad> opcionesEntidades = asignacionesPosibles.getOpcionesEntidades();
        return ResponseEntity.ok(opcionesEntidades);
    }

    @GetMapping("/realizadas")
    public ResponseEntity<List<Asignacion>> getAsignacionesRealizadas() {
        return ResponseEntity.ok(asignacionService.getAsignacionesRealizadas());
    }

    @PostMapping("/asignar")
    public ResponseEntity<?> asignarDonacion(@RequestBody AsignarDTO asignarDTO) {
        int idDonacion = asignarDTO.getIdDonacion();
        String documentoEntidad = asignarDTO.getDocumentoEntidad();

        if (idDonacion <= 0 || documentoEntidad == null || documentoEntidad.isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        AsignacionesPosibles asignacionesPosibles = asignacionService.obtenerAsignacionesPosiblesDonacion(idDonacion);

        if (asignacionesPosibles == null) {
            return ResponseEntity.notFound().build();
        }

        try {
            asignacionesPosibles.asignar(documentoEntidad);
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }

        return ResponseEntity.ok().build();
    }
}
