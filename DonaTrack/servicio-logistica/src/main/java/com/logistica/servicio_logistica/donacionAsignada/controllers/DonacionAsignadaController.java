package com.logistica.servicio_logistica.donacionAsignada.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.logistica.servicio_logistica.donacionAsignada.models.DonacionAsignada;
import com.logistica.servicio_logistica.donacionAsignada.service.GestorDonaciones;

@RestController
@RequestMapping("/donacion")
public class DonacionAsignadaController {
    private final GestorDonaciones gestorDonaciones;

    public DonacionAsignadaController(GestorDonaciones gestorDonaciones) {
        this.gestorDonaciones = gestorDonaciones;
    }

    @PostMapping
    public ResponseEntity<Void> agregarDonacion(@RequestBody DonacionAsignada donacion) {
        gestorDonaciones.agregarDonacion(donacion);
        return ResponseEntity.ok().build();
    }
}