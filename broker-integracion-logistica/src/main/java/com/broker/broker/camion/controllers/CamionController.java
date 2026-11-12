package com.broker.broker.camion.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.camion.service.EnrutadorCamion;

@RestController
@RequestMapping("/camiones")
public class CamionController {
    private final EnrutadorCamion enrutadorCamion;

    public CamionController(EnrutadorCamion enrutadorCamion) {
        this.enrutadorCamion = enrutadorCamion;
    }

    @GetMapping("/{patente}/ubicacion")
    public ResponseEntity<String> obtenerUbicacion(@PathVariable String patente) {
        return enrutadorCamion.obtenerUbicacion(patente);
    }
}
