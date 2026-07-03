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

@RestController
@RequestMapping("/camiones")
public class CamionesController {

    private final GestorEntregas gestorEntregas;

    public CamionesController(GestorEntregas gestorEntregas) {
        this.gestorEntregas = gestorEntregas;
    }

    @GetMapping
    public ResponseEntity<List<Camion>> getCamiones() {
        return ResponseEntity.ok(gestorEntregas.getCamionesDisponibles());
    }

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

    @DeleteMapping("/{patente}")
    public ResponseEntity<Void> eliminarCamion(@PathVariable String patente) {
        gestorEntregas.eliminarCamion(patente);
        return ResponseEntity.ok().build();
    }
}
