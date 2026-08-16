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
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.camion.models.Camion;
import com.logistica.servicio_logistica.camion.services.GestorCamiones;

@RestController
@RequestMapping("/camiones")
public class CamionController {
    private final GestorCamiones gestorCamiones;

    public CamionController(GestorCamiones gestorCamiones) {
        this.gestorCamiones = gestorCamiones;
    }

    @GetMapping("/")
    public ResponseEntity<List<Camion>> listarCamiones() {
        return ResponseEntity.ok(gestorCamiones.getCamiones());
    }

    @GetMapping("/disponible")
    public ResponseEntity<List<Camion>> listarCamionesDisponibles() {
        return ResponseEntity.ok(gestorCamiones.buscarCamionesDisponibles());
    }

    @GetMapping("/{patente}")
    public ResponseEntity<Camion> obtenerCamion(@PathVariable String patente) {
        Camion camion = gestorCamiones.buscarCamion(patente);

        if (camion == null) {
            return ResponseEntity.notFound().build();
        }

        return ResponseEntity.ok(camion);
    }

    @PostMapping("/")
    public ResponseEntity<String> agregarCamion(@RequestBody Camion camion) {
        gestorCamiones.agregarCamion(camion);
        return ResponseEntity.ok("Camión agregado exitosamente.");
    }

    @PatchMapping("/{patente}/disponibilidad")
    public ResponseEntity<String> cambiarDisponibilidadCamion(@PathVariable String patente) {
        Camion camion = gestorCamiones.buscarCamion(patente);

        if (camion == null) {
            return ResponseEntity.notFound().build();
        }

        camion.setDisponible(!camion.estaDisponible());
        String mensaje = camion.estaDisponible() ? "El camión pasa a estar disponible." : "El camion deja de estar disponible.";
        return ResponseEntity.ok(mensaje);
    }

    @PatchMapping("/{patente}")
    public ResponseEntity<String> modificarCamion(@PathVariable String patente, @RequestBody Camion camionModificado) {
        Camion camion = gestorCamiones.buscarCamion(patente);

        if (camion == null) {
            return ResponseEntity.notFound().build();
        }

        if (camionModificado.getVolumen() < 0 || camionModificado.getAltura() < 0 || camionModificado.getCarga() < 0) {
            return ResponseEntity.badRequest().build();
        }

        if (camionModificado.getVolumen() != camion.getVolumen()) {
            camion.setVolumen(camionModificado.getVolumen());
        }
        if (camionModificado.getAltura() != camion.getAltura()) {
            camion.setAltura(camionModificado.getAltura());
        }
        if (camionModificado.getCarga() != camion.getCarga()) {
            camion.setCarga(camionModificado.getCarga());
        }
        if (camionModificado.estaDisponible() != camion.estaDisponible()) {
            camion.setDisponible(camionModificado.estaDisponible());
        }

        return ResponseEntity.ok("Camión modificado exitosamente.");
    }

    @DeleteMapping("/{patente}")
    public ResponseEntity<String> eliminarCamion(@PathVariable String patente) {
        Camion camion = gestorCamiones.buscarCamion(patente);

        if (camion == null) {
            return ResponseEntity.notFound().build();
        }

        gestorCamiones.eliminarCamion(patente);
        return ResponseEntity.ok("Camión eliminado exitosamente.");
    }
}