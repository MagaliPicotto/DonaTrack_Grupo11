package com.broker.broker.camion.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.autorizacion.anotaciones.Roles;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.camion.service.EnrutadorCamion;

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
    @Roles({ Rol.ADMIN, Rol.DONANTE, Rol.ENTIDAD_BENEFICIARIA })
    @GetMapping("/{patente}/ubicacion")
    public ResponseEntity<String> obtenerUbicacion(@PathVariable String patente) {
        return enrutadorCamion.obtenerUbicacion(patente);
    }

    @Roles(Rol.ADMIN)
    @GetMapping
    public ResponseEntity<String> listar() {
        return enrutadorCamion.listar();
    }

    @Roles(Rol.ADMIN)
    @GetMapping("/disponibles")
    public ResponseEntity<String> listarDisponibles() {
        return enrutadorCamion.listarDisponibles();
    }

    @Roles(Rol.ADMIN)
    @GetMapping("/{patente}")
    public ResponseEntity<String> obtener(@PathVariable String patente) {
        return enrutadorCamion.obtener(patente);
    }

    @Roles(Rol.ADMIN)
    @PostMapping
    public ResponseEntity<String> agregar(@RequestBody String camion) {
        return enrutadorCamion.agregar(camion);
    }

    @Roles(Rol.ADMIN)
    @PatchMapping("/{patente}")
    public ResponseEntity<String> modificar(@PathVariable String patente, @RequestBody String camion) {
        return enrutadorCamion.modificar(patente, camion);
    }

    @Roles(Rol.ADMIN)
    @PatchMapping("/{patente}/disponibilidad")
    public ResponseEntity<String> cambiarDisponibilidad(@PathVariable String patente) {
        return enrutadorCamion.cambiarDisponibilidad(patente);
    }

    @Roles(Rol.ADMIN)
    @DeleteMapping("/{patente}")
    public ResponseEntity<String> eliminar(@PathVariable String patente) {
        return enrutadorCamion.eliminar(patente);
    }
}
