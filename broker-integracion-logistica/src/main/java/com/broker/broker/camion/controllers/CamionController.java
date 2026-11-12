package com.broker.broker.camion.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.camion.service.EnrutadorCamion;
import com.broker.broker.seguridad.Permisos;

/**
 * Camiones. El ABM (R18, solo admins) se expone acá porque logística solo acepta el token interno: el broker valida
 * el usuario y reenvía. El cuerpo de alta/modificación tiene el formato de la API de logística.
 */
@RestController
@RequestMapping("/camiones")
public class CamionController {
    private final EnrutadorCamion enrutadorCamion;

    public CamionController(EnrutadorCamion enrutadorCamion) {
        this.enrutadorCamion = enrutadorCamion;
    }

    /** La ubicación del camión no es un dato personal: la ve cualquier usuario logueado que sigue una entrega. */
    @PreAuthorize("hasAnyRole('ADMIN','DONANTE','ENTIDAD_BENEFICIARIA')")
    @GetMapping("/{patente}/ubicacion")
    public ResponseEntity<String> obtenerUbicacion(@PathVariable String patente) {
        return enrutadorCamion.obtenerUbicacion(patente);
    }

    @PreAuthorize(Permisos.ADMIN)
    @GetMapping
    public ResponseEntity<String> listar() {
        return enrutadorCamion.listar();
    }

    @PreAuthorize(Permisos.ADMIN)
    @GetMapping("/disponibles")
    public ResponseEntity<String> listarDisponibles() {
        return enrutadorCamion.listarDisponibles();
    }

    @PreAuthorize(Permisos.ADMIN)
    @GetMapping("/{patente}")
    public ResponseEntity<String> obtener(@PathVariable String patente) {
        return enrutadorCamion.obtener(patente);
    }

    @PreAuthorize(Permisos.ADMIN)
    @PostMapping
    public ResponseEntity<String> agregar(@RequestBody String camion) {
        return enrutadorCamion.agregar(camion);
    }

    @PreAuthorize(Permisos.ADMIN)
    @PatchMapping("/{patente}")
    public ResponseEntity<String> modificar(@PathVariable String patente, @RequestBody String camion) {
        return enrutadorCamion.modificar(patente, camion);
    }

    @PreAuthorize(Permisos.ADMIN)
    @PatchMapping("/{patente}/disponibilidad")
    public ResponseEntity<String> cambiarDisponibilidad(@PathVariable String patente) {
        return enrutadorCamion.cambiarDisponibilidad(patente);
    }

    @PreAuthorize(Permisos.ADMIN)
    @DeleteMapping("/{patente}")
    public ResponseEntity<String> eliminar(@PathVariable String patente) {
        return enrutadorCamion.eliminar(patente);
    }
}
