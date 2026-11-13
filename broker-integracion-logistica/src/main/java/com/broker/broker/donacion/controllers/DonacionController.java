package com.broker.broker.donacion.controllers;

import java.util.List;
import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.autorizacion.anotaciones.Roles;
import com.broker.broker.autorizacion.models.Rol;
import com.broker.broker.donacion.dto.DonacionAsignada;
import com.broker.broker.donacion.service.EnrutadorDonacion;

@RestController
@RequestMapping("/donaciones")
public class DonacionController {
    private final EnrutadorDonacion enrutadorDonacion;

    public DonacionController(EnrutadorDonacion enrutadorDonacion) {
        this.enrutadorDonacion = enrutadorDonacion;
    }

    @Roles(Rol.SERVICIO)
    @PostMapping
    public ResponseEntity<String> agregarDonacion(@RequestBody DonacionAsignada donacion) {
        return enrutadorDonacion.enviarDonacion(donacion);
    }

    @Roles(Rol.SERVICIO)
    @GetMapping("/listas-para-entrega")
    public ResponseEntity<List<UUID>> listasParaEntrega() {
        return ResponseEntity.ok(enrutadorDonacion.buscarDonacionesListasParaEntrega());
    }
}
