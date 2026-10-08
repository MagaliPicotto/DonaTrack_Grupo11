package com.broker.broker.donacion.controllers;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.donacion.dto.DonacionAsignada;
import com.broker.broker.donacion.service.EnrutadorDonacion;

@RestController
@RequestMapping("/donaciones")
public class DonacionController {
    private final EnrutadorDonacion enrutadorDonacion;

    public DonacionController(EnrutadorDonacion enrutadorDonacion) {
        this.enrutadorDonacion = enrutadorDonacion;
    }

    @PostMapping
    public ResponseEntity<String> agregarDonacion(@RequestBody DonacionAsignada donacion) {
        return enrutadorDonacion.enviarDonacion(donacion);
    }
}
