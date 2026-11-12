package com.broker.broker.ruta.controllers;

import org.springframework.security.access.prepost.PreAuthorize;
import com.broker.broker.seguridad.Permisos;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.broker.broker.ruta.service.EnrutadorRuta;

@RestController
@PreAuthorize(Permisos.ADMIN_O_CHOFER)
@RequestMapping("/rutas")
public class RutaController {
    private final EnrutadorRuta enrutadorRuta;

    public RutaController(EnrutadorRuta enrutadorRuta) {
        this.enrutadorRuta = enrutadorRuta;
    }

    @GetMapping
    public ResponseEntity<String> obtenerRuta(@RequestParam String patente, @RequestParam String fecha) {
        return enrutadorRuta.obtenerRuta(patente, fecha);
    }

    @GetMapping("/siguiente")
    public ResponseEntity<String> obtenerSiguienteEntrega(@RequestParam String patente, @RequestParam String fecha) {
        return enrutadorRuta.obtenerSiguienteEntrega(patente, fecha);
    }

    @PostMapping("/iniciar")
    public ResponseEntity<String> iniciarRuta(@RequestParam String patente, @RequestParam String fecha) {
        return enrutadorRuta.iniciarRuta(patente, fecha);
    }
}
